package com.nitish.underwriting.intake;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * What the intake agent copies out of the applicant's text.
 * This record is the contract with the model: every component becomes a box in the JSON schema.
 * Keep it pure data. No computed values, no helper methods (the model would be asked to fill them).
 */
public record LoanApplication(

        @JsonPropertyDescription("Applicant's full name exactly as written. null if not stated.")
        @NotBlank
        String applicantName,

        @JsonPropertyDescription("Employment status. null if not stated.")
        @NotNull
        EmploymentStatus employmentStatus,

        @JsonPropertyDescription("Income amount exactly as written, as a plain number without currency signs or commas. "
                + "Do not convert between monthly and yearly. null if not stated.")
        @NotNull @Positive
        BigDecimal incomeAmount,

        @JsonPropertyDescription("YEARLY if the income is per year, MONTHLY if it is per month. null if not stated.")
        @NotNull
        IncomePeriod incomePeriod,

        @JsonPropertyDescription("Total monthly payments on existing debts, as a plain number. "
                + "0 if the applicant says they have no debts. null if not stated.")
        @NotNull @PositiveOrZero
        BigDecimal monthlyDebtPayments,

        @JsonPropertyDescription("Loan amount the applicant asks for, as a plain number. null if not stated.")
        @NotNull @Positive
        BigDecimal requestedAmount,

        @JsonPropertyDescription("Loan term in months, as written. null if not stated.")
        @NotNull @Min(6) @Max(360)
        Integer termMonths,

        @JsonPropertyDescription("Purpose of the loan. null if not stated.")
        @NotNull
        LoanPurpose purpose) {

    public enum EmploymentStatus {EMPLOYED, SELF_EMPLOYED, UNEMPLOYED, RETIRED, STUDENT}

    public enum IncomePeriod {YEARLY, MONTHLY}

    public enum LoanPurpose {HOME_PURCHASE, REFINANCE, AUTO, PERSONAL, BUSINESS, EDUCATION, OTHER}
}
