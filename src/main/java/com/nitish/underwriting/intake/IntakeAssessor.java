package com.nitish.underwriting.intake;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Turns an extracted application into a status. Plain Java: no model call in here.
 * Missing values -> MISSING_INFO (ask the applicant). Impossible values or policy problems -> NEEDS_REVIEW (human).
 * Nothing in here goes back to the model: retry fixes format, never facts.
 */
@Component
public class IntakeAssessor {

    public record Assessment(IntakeResult.Status status,
                             BigDecimal annualIncome,
                             List<String> missingFields,
                             List<String> problems) {}

    private final Validator validator;
    private final IntakeRules rules;

    public IntakeAssessor(Validator validator, IntakeRules rules) {
        this.validator = validator;
        this.rules = rules;
    }

    public Assessment assess(LoanApplication app) {
        Set<ConstraintViolation<LoanApplication>> violations = validator.validate(app);
        BigDecimal annualIncome = IntakeRules.annualIncome(app);

        List<String> missing = violations.stream()
                .filter(IntakeAssessor::isMissingValue)
                .map(v -> v.getPropertyPath().toString())
                .sorted()
                .toList();
        if (!missing.isEmpty()) {
            return new Assessment(IntakeResult.Status.MISSING_INFO, annualIncome, missing, List.of());
        }

        List<String> problems = new ArrayList<>(violations.stream()
                .map(v -> "FIELD " + v.getPropertyPath() + ": " + v.getMessage())
                .sorted()
                .toList());
        if (problems.isEmpty()) {
            rules.check(app).forEach(r -> problems.add(r.code() + ": " + r.message()));
        }

        IntakeResult.Status status = problems.isEmpty() ? IntakeResult.Status.VALID : IntakeResult.Status.NEEDS_REVIEW;
        return new Assessment(status, annualIncome, List.of(), List.copyOf(problems));
    }

    private static boolean isMissingValue(ConstraintViolation<?> violation) {
        Annotation annotation = violation.getConstraintDescriptor().getAnnotation();
        return annotation instanceof NotNull || annotation instanceof NotBlank;
    }
}