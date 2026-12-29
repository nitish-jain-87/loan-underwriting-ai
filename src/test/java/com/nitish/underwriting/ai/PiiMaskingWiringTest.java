package com.nitish.underwriting.ai;

import com.nitish.underwriting.privacy.PiiMasker;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Proves the production wiring (AiConfig.configure) masks before the model and restores after it.
 * No Spring context, no Ollama: a fake ChatModel records what it receives.
 */
class PiiMaskingWiringTest {

    // p1-all-pii text from scripts/bench-w1d2.sh
    private static final String P1 = "My name is Maria Lopez, SSN 123-45-6789, email maria.lopez@example.com, "
            + "phone 312-555-0147. I am employed as a nurse and earn 85,000 dollars a year. "
            + "I pay 600 dollars a month for my car loan. "
            + "I want to borrow 20,000 dollars over 60 months to buy a car.";

    @Test
    void testA_modelReceivesOnlyPlaceholders() {
        RecordingChatModel model = new RecordingChatModel("ok");

        client(model).prompt().user(P1).call().content();

        String received = model.received.getInstructions().stream()
                .map(Message::getText)
                .collect(Collectors.joining("\n"));
        assertThat(received)
                .doesNotContain("Maria Lopez", "123-45-6789", "maria.lopez@example.com", "312-555-0147")
                .contains("[SSN_1]");
    }

    @Test
    void testB_answerIsRestoredForTheCaller() {
        RecordingChatModel model = new RecordingChatModel("{\"applicantName\":\"[NAME_1]\"}");

        String content = client(model).prompt().user(P1).call().content();

        assertThat(content)
                .contains("Maria Lopez")
                .doesNotContain("[NAME_1]");
    }

    @Test
    void testC_streamingFailsClosed() {
        RecordingChatModel model = new RecordingChatModel("ok");

        assertThatThrownBy(() -> client(model).prompt().user(P1).stream().content().blockLast())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private static ChatClient client(ChatModel model) {
        return AiConfig.configure(ChatClient.builder(model), new PiiMaskingAdvisor(new PiiMasker()));
    }

    /** Records the Prompt the model actually received (after all advisors) and returns a fixed answer. */
    static final class RecordingChatModel implements ChatModel {

        private final String answer;
        Prompt received;

        RecordingChatModel(String answer) {
            this.answer = answer;
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            this.received = prompt;
            return new ChatResponse(List.of(new Generation(new AssistantMessage(answer))));
        }
    }
}
