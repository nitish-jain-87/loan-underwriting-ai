package com.nitish.underwriting.privacy;

import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * Replaces PII in text with reversible placeholders like {@code [NAME_1]} and puts the originals back later.
 * Stateless: the placeholder-to-original map is owned by the caller. Deliberately has no logging,
 * because this class holds raw PII in memory.
 */
@Component
public class PiiMasker {

    private enum Type { EMAIL, SSN, CARD, PHONE, NAME }

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern SSN = Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b");
    private static final Pattern CARD = Pattern.compile("\\b(?:\\d[ -]?){12,18}\\d\\b");
    private static final Pattern PHONE = Pattern.compile(
            "(?<!\\d)(?:\\+1[ .-]?)?\\(?\\d{3}\\)?[ .-]\\d{3}[ .-]\\d{4}(?!\\d)");
    private static final Pattern NAME = Pattern.compile(
            "(?i:\\b(?:my name is|i am|i'm|name:|this is)\\s+)(\\p{Lu}[\\p{L}'-]+(?:\\s+\\p{Lu}[\\p{L}'-]+){0,2})");

    /** Masks EMAIL, SSN, CARD, PHONE, NAME in this order and records {@code placeholder -> original}. */
    public String mask(String text, Map<String, String> originals) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String result = replace(text, EMAIL, Type.EMAIL, 0, originals, s -> true);
        result = replace(result, SSN, Type.SSN, 0, originals, s -> true);
        result = replace(result, CARD, Type.CARD, 0, originals, PiiMasker::passesLuhn);
        result = replace(result, PHONE, Type.PHONE, 0, originals, s -> true);
        result = replace(result, NAME, Type.NAME, 1, originals, s -> true);
        return result;
    }

    /** Puts every original value back in place of its placeholder. */
    public String restore(String text, Map<String, String> originals) {
        if (text == null || originals.isEmpty()) {
            return text;
        }
        String result = text;
        for (Map.Entry<String, String> e : originals.entrySet()) {
            result = result.replace(e.getKey(), e.getValue());
        }
        return result;
    }

    private static String replace(String text, Pattern pattern, Type type, int group,
                                  Map<String, String> originals, Predicate<String> accept) {
        Matcher m = pattern.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String found = m.group(group);
            if (!accept.test(found)) {
                m.appendReplacement(out, Matcher.quoteReplacement(m.group()));
                continue;
            }
            String placeholder = placeholderFor(found, type, originals);
            String whole = m.group();
            String replaced = whole.substring(0, m.start(group) - m.start())
                    + placeholder
                    + whole.substring(m.end(group) - m.start());
            m.appendReplacement(out, Matcher.quoteReplacement(replaced));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static String placeholderFor(String original, Type type, Map<String, String> originals) {
        for (Map.Entry<String, String> e : originals.entrySet()) {
            if (e.getValue().equals(original)) {
                return e.getKey();
            }
        }
        String prefix = "[" + type.name() + "_";
        long used = originals.keySet().stream().filter(k -> k.startsWith(prefix)).count();
        String placeholder = prefix + (used + 1) + "]";
        originals.put(placeholder, original);
        return placeholder;
    }

    static boolean passesLuhn(String candidate) {
        String digits = candidate.replaceAll("[ -]", "");
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }
}
