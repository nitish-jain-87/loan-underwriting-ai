package com.nitish.underwriting.intake;

import org.junit.jupiter.api.Test;
import org.springframework.ai.converter.BeanOutputConverter;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LoanApplicationSchemaTest {

    @Test
    void schemaHasOurBoxesTheirLabelsAndNoComputedValues() throws Exception {
        String schema = new BeanOutputConverter<>(LoanApplication.class).getJsonSchema();

        // Evidence file: exactly what the model receives.
        Path out = Path.of("experiments/w1d1/schema.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, schema);

        assertThat(schema).contains("\"incomeAmount\"", "\"incomePeriod\"", "\"MONTHLY\"", "\"SELF_EMPLOYED\"");
        assertThat(schema).contains("null if not stated");   // descriptions reached the schema
        assertThat(schema).doesNotContain("annualIncome");   // the model never computes it
    }
}