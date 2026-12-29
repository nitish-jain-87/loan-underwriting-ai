package com.nitish.underwriting.ai;

import com.nitish.underwriting.privacy.PiiMasker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Masks PII in every user message before the model call and restores it in the answer.
 * Call only: streaming is blocked (fail closed).
 */
@Component
public class PiiMaskingAdvisor implements CallAdvisor, StreamAdvisor {

    private static final Logger log = LoggerFactory.getLogger(PiiMaskingAdvisor.class);

    /** Outside chat memory (+200) and tool calling (+300): they only ever see masked text. */
    public static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 100;

    private final PiiMasker masker;

    public PiiMaskingAdvisor(PiiMasker masker) {
        this.masker = masker;
    }

    @Override
    public String getName() {
        return "PiiMaskingAdvisor";
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        Map<String, String> originals = new LinkedHashMap<>(); // the key sheet: this call only, never a field

        List<Message> maskedMessages = request.prompt().getInstructions().stream()
                .map(message -> message instanceof UserMessage user
                        ? (Message) user.mutate().text(masker.mask(user.getText(), originals)).build()
                        : message)
                .toList();
        ChatClientRequest maskedRequest = request.mutate()
                .prompt(request.prompt().mutate().messages(maskedMessages).build())
                .build();
        log.debug("pii masked placeholders={}", originals.size());

        ChatClientResponse response = chain.nextCall(maskedRequest);
        return originals.isEmpty() ? response : restore(response, originals);
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        return Flux.error(new UnsupportedOperationException(
                "Streaming is blocked: PII masking supports call() only"));
    }

    private ChatClientResponse restore(ChatClientResponse response, Map<String, String> originals) {
        ChatResponse chatResponse = response.chatResponse();
        if (chatResponse == null) {
            return response;
        }
        List<Generation> restored = chatResponse.getResults().stream()
                .map(g -> new Generation(
                        g.getOutput().mutate()                       // keeps tool calls, properties, media
                                .content(masker.restore(g.getOutput().getText(), originals))
                                .build(),
                        g.getMetadata()))                            // keeps finish reason
                .toList();
        ChatResponse restoredResponse = new ChatResponse(restored, chatResponse.getMetadata()); // keeps model + usage
        return response.mutate().chatResponse(restoredResponse).build();
    }
}
