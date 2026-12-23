package com.nitish.underwriting.intake;

import com.nitish.underwriting.intake.LoanApplication.EmploymentStatus;
import com.nitish.underwriting.intake.LoanApplication.IncomePeriod;
import com.nitish.underwriting.intake.LoanApplication.LoanPurpose;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.nitish.underwriting.intake.IntakeRulesTest.app;
import static org.assertj.core.api.Assertions.assertThat;

class IntakeAssessorTest {

    private static ValidatorFactory factory;
    private static IntakeAssessor assessor;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        assessor = new IntakeAssessor(factory.getValidator(), new IntakeRules());
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void completeCleanApplicationIsValid() {
        var result = assessor.assess(app("85000", IncomePeriod.YEARLY, "600", "20000", 60, LoanPurpose.AUTO));
        assertThat(result.status()).isEqualTo(IntakeResult.Status.VALID);
        assertThat(result.annualIncome()).isEqualByComparingTo("85000");
    }

    @Test
    void missingIncomeIsMissingInfoNeverAGuess() {
        var noIncome = new LoanApplication("Priya Shah", EmploymentStatus.EMPLOYED, null, null,
                BigDecimal.ZERO, new BigDecimal("30000"), 48, LoanPurpose.PERSONAL);
        var result = assessor.assess(noIncome);
        assertThat(result.status()).isEqualTo(IntakeResult.Status.MISSING_INFO);
        assertThat(result.missingFields()).containsExactly("incomeAmount", "incomePeriod");
        assertThat(result.annualIncome()).isNull();
    }

    @Test
    void blankNameCountsAsMissing() {
        var blankName = new LoanApplication("  ", EmploymentStatus.EMPLOYED, new BigDecimal("85000"),
                IncomePeriod.YEARLY, BigDecimal.ZERO, new BigDecimal("20000"), 60, LoanPurpose.AUTO);
        assertThat(assessor.assess(blankName).missingFields()).containsExactly("applicantName");
    }

    @Test
    void impossibleTermIsAFieldProblemAndRulesAreSkipped() {
        var result = assessor.assess(app("85000", IncomePeriod.YEARLY, "0", "20000", 600, LoanPurpose.AUTO));
        assertThat(result.status()).isEqualTo(IntakeResult.Status.NEEDS_REVIEW);
        assertThat(result.problems()).singleElement().asString().startsWith("FIELD termMonths");
    }

    @Test
    void policyViolationNeedsReview() {
        var result = assessor.assess(app("40000", IncomePeriod.YEARLY, "900", "400000", 120, LoanPurpose.BUSINESS));
        assertThat(result.status()).isEqualTo(IntakeResult.Status.NEEDS_REVIEW);
        assertThat(result.problems()).anyMatch(p -> p.startsWith("AMOUNT_TO_INCOME"));
    }
}