package com.nitish.underwriting.intake;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Lending policy checks in plain Java. The LLM never sees these as instructions and never runs them.
 * Hard limits stay here even after Week 2 (RAG): retrieved policy text is never a hard limit.
 */
@Component
public class IntakeRules {

    static final BigDecimal MAX_REQUESTED_AMOUNT = new BigDecimal("500000");
    static final BigDecimal MAX_AMOUNT_TO_INCOME = new BigDecimal("5");
    static final int MAX_AUTO_TERM_MONTHS = 84;
    private static final BigDecimal TWELVE = BigDecimal.valueOf(12);

    /**
     * Yearly income, computed in Java. The model only copies amount + period.
     */
    public static BigDecimal annualIncome(LoanApplication app) {
        if (app.incomeAmount() == null || app.incomePeriod() == null) {
            return null;
        }
        return switch (app.incomePeriod()) {
            case YEARLY -> app.incomeAmount();
            case MONTHLY -> app.incomeAmount().multiply(TWELVE);
        };
    }

    /**
     * Call only after Bean Validation passed: all values present and possible.
     */
    public List<RuleViolation> check(LoanApplication app) {
        List<RuleViolation> violations = new ArrayList<>();
        BigDecimal income = annualIncome(app);

        if (app.requestedAmount().compareTo(MAX_REQUESTED_AMOUNT) > 0) {
            violations.add(new RuleViolation("MAX_AMOUNT",
                    "Requested amount is above the policy maximum of " + MAX_REQUESTED_AMOUNT));
        }
        if (app.requestedAmount().compareTo(income.multiply(MAX_AMOUNT_TO_INCOME)) > 0) {
            violations.add(new RuleViolation("AMOUNT_TO_INCOME",
                    "Requested amount is more than " + MAX_AMOUNT_TO_INCOME + " times annual income"));
        }
        if (app.monthlyDebtPayments().multiply(TWELVE).compareTo(income) >= 0) {
            violations.add(new RuleViolation("DEBT_EXCEEDS_INCOME",
                    "Yearly debt payments are equal to or above annual income"));
        }
        if (app.purpose() == LoanApplication.LoanPurpose.AUTO && app.termMonths() > MAX_AUTO_TERM_MONTHS) {
            violations.add(new RuleViolation("AUTO_TERM",
                    "Auto loans can't be longer than " + MAX_AUTO_TERM_MONTHS + " months"));
        }
        return List.copyOf(violations);
    }

    public record RuleViolation(String code, String message) {
    }
}