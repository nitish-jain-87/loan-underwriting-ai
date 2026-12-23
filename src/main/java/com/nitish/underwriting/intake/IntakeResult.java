package com.nitish.underwriting.intake;

import java.math.BigDecimal;
import java.util.List;

/** Response of POST /api/intake/applications. */
public record IntakeResult(
        Status status,
        OutputMode mode,
        LoanApplication application,
        BigDecimal annualIncome,
        List<String> missingFields,
        List<String> problems,
        String error,
        String model,
        Integer promptTokens,
        Integer completionTokens,
        long latencyMs) {

    public enum Status { VALID, MISSING_INFO, NEEDS_REVIEW, EXTRACTION_FAILED }

    static IntakeResult failed(OutputMode mode, String error, long latencyMs) {
        return new IntakeResult(Status.EXTRACTION_FAILED, mode, null, null,
                List.of(), List.of(), error, null, null, null, latencyMs);
    }
}