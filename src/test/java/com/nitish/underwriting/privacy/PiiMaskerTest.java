package com.nitish.underwriting.privacy;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Test cases 1-10 from notes/week1-day2.md, Step 1 spec table. Expected values are owned by Nitish. */
class PiiMaskerTest {

    private final PiiMasker masker = new PiiMasker();

    @Test
    void case01_masksEmail() {
        Map<String, String> originals = new LinkedHashMap<>();

        String masked = masker.mask("email maria.lopez@example.com", originals);

        assertThat(masked).isEqualTo("email [EMAIL_1]");
        assertThat(originals).containsExactly(Map.entry("[EMAIL_1]", "maria.lopez@example.com"));
    }

    @Test
    void case02_masksSsn() {
        Map<String, String> originals = new LinkedHashMap<>();

        String masked = masker.mask("SSN 123-45-6789", originals);

        assertThat(masked).isEqualTo("SSN [SSN_1]");
        assertThat(originals).containsExactly(Map.entry("[SSN_1]", "123-45-6789"));
    }

    @Test
    void case03_masksThreeUsPhoneFormats() {
        Map<String, String> originals = new LinkedHashMap<>();

        String masked = masker.mask("call 312-555-0147 or (312) 555-0147 or +1 312.555.0147", originals);

        assertThat(masked).isEqualTo("call [PHONE_1] or [PHONE_2] or [PHONE_3]");
        assertThat(originals).hasSize(3);
    }

    @Test
    void case04_masksCardThatPassesLuhn() {
        Map<String, String> originals = new LinkedHashMap<>();

        String masked = masker.mask("card 4111 1111 1111 1111", originals);

        assertThat(masked).isEqualTo("card [CARD_1]");
        assertThat(originals).hasSize(1);
    }

    @Test
    void case05_keepsSixteenDigitNumberThatFailsLuhn() {
        Map<String, String> originals = new LinkedHashMap<>();
        String input = "order 1234 5678 9012 3456";

        String masked = masker.mask(input, originals);

        assertThat(masked).isEqualTo(input);
        assertThat(originals).isEmpty();
    }

    @Test
    void case06_keepsAmountsWithCommas() {
        Map<String, String> originals = new LinkedHashMap<>();
        String input = "earn 85,000 and borrow 1,000,000";

        String masked = masker.mask(input, originals);

        assertThat(masked).isEqualTo(input);
        assertThat(originals).isEmpty();
    }

    @Test
    void case07_masksNameAfterCueAndKeepsCueWord() {
        Map<String, String> originals = new LinkedHashMap<>();

        String masked = masker.mask("My name is Maria Lopez. I am employed.", originals);

        assertThat(masked).isEqualTo("My name is [NAME_1]. I am employed.");
        assertThat(originals).containsExactly(Map.entry("[NAME_1]", "Maria Lopez"));
    }

    @Test
    void case08_sameValueGetsSamePlaceholder() {
        Map<String, String> originals = new LinkedHashMap<>();

        String masked = masker.mask("I'm Priya Shah and my name is Priya Shah", originals);

        assertThat(masked).isEqualTo("I'm [NAME_1] and my name is [NAME_1]");
        assertThat(originals).hasSize(1);
    }

    @Test
    void case09_benchP1AllPii_maskThenRestoreGivesBackExactInput() {
        // p1-all-pii text from scripts/bench-w1d2.sh
        String input = "My name is Maria Lopez, SSN 123-45-6789, email maria.lopez@example.com, phone 312-555-0147. "
                + "I am employed as a nurse and earn 85,000 dollars a year. I pay 600 dollars a month for my car loan. "
                + "I want to borrow 20,000 dollars over 60 months to buy a car.";
        Map<String, String> originals = new LinkedHashMap<>();

        String masked = masker.mask(input, originals);
        String restored = masker.restore(masked, originals);

        assertThat(restored).isEqualTo(input);
    }

    @Test
    void case10_knownGap_nameWithoutCueWord_needsNer() {
        // Known gap: a name without a cue word is NOT masked. Fixing this needs NER (Week 4 hardening).
        Map<String, String> originals = new LinkedHashMap<>();
        String input = "Please contact Daniel Kim about this loan.";

        String masked = masker.mask(input, originals);

        assertThat(masked).isEqualTo(input);
        assertThat(originals).isEmpty();
    }

    @Test
    void case11_masksDateOfBirth() {
        Map<String, String> originals = new LinkedHashMap<>();

        String masked = masker.mask("born 04/12/1985", originals);

        assertThat(masked).isEqualTo("born [DOB_1]");
    }

    @Test
    void case12_restoresPlaceholderWithoutBrackets() {
        Map<String, String> originals = new LinkedHashMap<>();
        originals.put("[NAME_1]", "Tom Becker");

        String restored = masker.restore("{\"applicantName\":\"NAME_1\"}", originals);

        assertThat(restored).isEqualTo("{\"applicantName\":\"Tom Becker\"}");
    }

    @Test
    void case13_bareRestoreNeverMatchesInsideLongerPlaceholder() {
        Map<String, String> originals = new LinkedHashMap<>();
        originals.put("[NAME_1]", "Tom Becker");

        String restored = masker.restore("NAME_10", originals);

        assertThat(restored).isEqualTo("NAME_10");
    }
}
