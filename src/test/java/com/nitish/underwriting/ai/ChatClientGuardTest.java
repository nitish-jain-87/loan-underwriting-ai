package com.nitish.underwriting.ai;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * One door: only AiConfig may build a ChatClient. Any other main class that builds its own
 * would skip the PiiMaskingAdvisor.
 */
class ChatClientGuardTest {

    private static final Path MAIN = Path.of("src/main/java");
    private static final Path ALLOWED = Path.of("com/nitish/underwriting/ai/AiConfig.java");
    private static final List<String> FORBIDDEN = List.of("ChatClient.builder(", "ChatClient.create(", "ChatClient.Builder");

    @Test
    void onlyAiConfigBuildsAChatClient() throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(MAIN)) {
            files = walk.filter(p -> p.toString().endsWith(".java")).toList();
        }
        assertThat(files).as("no .java files found under %s: wrong working directory?", MAIN.toAbsolutePath())
                .isNotEmpty();

        List<String> violations = new ArrayList<>();
        for (Path file : files) {
            if (MAIN.relativize(file).equals(ALLOWED)) {
                continue;
            }
            String source = read(file);
            for (String token : FORBIDDEN) {
                if (source.contains(token)) {
                    violations.add(MAIN.relativize(file) + " contains \"" + token + "\"");
                }
            }
        }

        assertThat(violations)
                .as("Only ai/AiConfig.java may build a ChatClient (one door for PII masking)")
                .isEmpty();
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
