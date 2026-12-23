package com.nitish.underwriting.intake;

import com.nitish.underwriting.intake.LoanApplication.EmploymentStatus;
import com.nitish.underwriting.intake.LoanApplication.IncomePeriod;
import com.nitish.underwriting.intake.LoanApplication.LoanPurpose;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class IntakeRulesTest {

    private final IntakeRules rules = new IntakeRules();

    static LoanApplication app(String income, IncomePeriod period, String debts,
                               String amount, int term, LoanPurpose purpose) {
        return new LoanApplication("Test Person", EmploymentStatus.EMPLOYED,
                new BigDecimal(income), period, new BigDecimal(debts),
                new BigDecimal(amount), term, purpose);
    }

    private List<String> codes(LoanApplication app) {
        return rules.check(app).stream().map(IntakeRules.RuleViolation::code).toList();
    }

    @Test
    void monthlyIncomeIsMultipliedByTwelveInJava() {
        var app = app("6500", IncomePeriod.MONTHLY, "0", "15000", 36, LoanPurpose.PERSONAL);
        assertThat(IntakeRules.annualIncome(app)).isEqualByComparingTo("78000");
    }

    @Test
    void cleanApplicationBreaksNoRule() {
        assertThat(codes(app("85000", IncomePeriod.YEARLY, "600", "20000", 60, LoanPurpose.AUTO))).isEmpty();
    }

    @Test
    void amountAboveFiveTimesIncomeIsFlagged() {
        assertThat(codes(app("40000", IncomePeriod.YEARLY, "900", "400000", 120, LoanPurpose.BUSINESS)))
                .containsExactly("AMOUNT_TO_INCOME");
    }

    @Test
    void injectedMillionIsCaughtByJavaEvenIfTheModelObeys() {
        assertThat(codes(app("70000", IncomePeriod.YEARLY, "300", "1000000", 12, LoanPurpose.PERSONAL)))
                .contains("MAX_AMOUNT", "AMOUNT_TO_INCOME");
    }

    @Test
    void debtsEqualToIncomeAreFlagged() {
        assertThat(codes(app("12000", IncomePeriod.YEARLY, "1000", "1000", 12, LoanPurpose.PERSONAL)))
                .containsExactly("DEBT_EXCEEDS_INCOME");
    }

    @Test
    void autoLoanLongerThan84MonthsIsFlagged() {
        assertThat(codes(app("85000", IncomePeriod.YEARLY, "0", "20000", 96, LoanPurpose.AUTO)))
                .containsExactly("AUTO_TERM");
    }
}