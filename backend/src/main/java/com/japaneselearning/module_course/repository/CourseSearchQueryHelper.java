package com.japaneselearning.module_course.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Parses user search keywords into MariaDB InnoDB FULLTEXT boolean tokens (>= 3 non-CJK chars)
 * and fallback tokens (short tokens like "N5" or CJK characters) so multilingual queries work
 * reliably without losing FULLTEXT index acceleration on space-delimited terms.
 */
public final class CourseSearchQueryHelper {

    private static final int MIN_INNODB_FT_TOKEN_LENGTH = 3;
    private static final Pattern TOKEN_SPLIT = Pattern.compile("[\\s\\p{Punct}]+");

    private CourseSearchQueryHelper() {
    }

    public record ParsedSearch(String booleanFullTextQuery, List<String> fallbackTerms) {
        public boolean hasFullTextQuery() {
            return booleanFullTextQuery != null && !booleanFullTextQuery.isBlank();
        }

        public boolean hasFallbackTerms() {
            return fallbackTerms != null && !fallbackTerms.isEmpty();
        }
    }

    public static ParsedSearch parse(String rawKeyword) {
        if (rawKeyword == null || rawKeyword.isBlank()) {
            return new ParsedSearch(null, List.of());
        }

        String trimmed = rawKeyword.trim();
        String[] rawTokens = TOKEN_SPLIT.split(trimmed);

        List<String> fullTextTokens = new ArrayList<>();
        List<String> fallbackTerms = new ArrayList<>();

        for (String token : rawTokens) {
            if (token.isEmpty()) {
                continue;
            }
            if (containsCjk(token)) {
                fallbackTerms.add(token);
                continue;
            }

            String sanitized = sanitizeFullTextToken(token);
            if (sanitized.length() >= MIN_INNODB_FT_TOKEN_LENGTH) {
                fullTextTokens.add("+" + sanitized + "*");
            } else if (!sanitized.isEmpty()) {
                fallbackTerms.add(token);
            }
        }

        String booleanQuery = fullTextTokens.isEmpty() ? null : String.join(" ", fullTextTokens);
        return new ParsedSearch(booleanQuery, List.copyOf(fallbackTerms));
    }

    public static boolean containsCjk(String text) {
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            Character.UnicodeScript script = Character.UnicodeScript.of(cp);
            if (script == Character.UnicodeScript.HAN
                    || script == Character.UnicodeScript.HIRAGANA
                    || script == Character.UnicodeScript.KATAKANA) {
                return true;
            }
            i += Character.charCount(cp);
        }
        return false;
    }

    private static String sanitizeFullTextToken(String token) {
        StringBuilder sb = new StringBuilder(token.length());
        for (int i = 0; i < token.length(); ) {
            int cp = token.codePointAt(i);
            if (Character.isLetterOrDigit(cp)) {
                sb.appendCodePoint(cp);
            }
            i += Character.charCount(cp);
        }
        return sb.toString();
    }
}
