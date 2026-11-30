package com.japaneselearning.module_course.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CourseSearchQueryHelperTest {

    @Test
    @DisplayName("Null or blank keyword returns empty ParsedSearch")
    void parse_nullOrBlank() {
        assertThat(CourseSearchQueryHelper.parse(null).hasFullTextQuery()).isFalse();
        assertThat(CourseSearchQueryHelper.parse("   ").hasFallbackTerms()).isFalse();
    }

    @Test
    @DisplayName("English and Vietnamese words >= 3 chars map to FULLTEXT boolean prefix query")
    void parse_latinAndVietnameseWords() {
        CourseSearchQueryHelper.ParsedSearch english = CourseSearchQueryHelper.parse("grammar reading");
        assertThat(english.booleanFullTextQuery()).isEqualTo("+grammar* +reading*");
        assertThat(english.fallbackTerms()).isEmpty();

        CourseSearchQueryHelper.ParsedSearch vietnamese = CourseSearchQueryHelper.parse("ngữ pháp");
        assertThat(vietnamese.booleanFullTextQuery()).isEqualTo("+ngữ* +pháp*");
        assertThat(vietnamese.fallbackTerms()).isEmpty();
    }

    @Test
    @DisplayName("Short tokens like N5 and CJK tokens route to fallback terms safely")
    void parse_shortAndCjkTokens() {
        CourseSearchQueryHelper.ParsedSearch shortToken = CourseSearchQueryHelper.parse("N5");
        assertThat(shortToken.hasFullTextQuery()).isFalse();
        assertThat(shortToken.fallbackTerms()).containsExactly("N5");

        CourseSearchQueryHelper.ParsedSearch cjk = CourseSearchQueryHelper.parse("日本語 文法");
        assertThat(cjk.hasFullTextQuery()).isFalse();
        assertThat(cjk.fallbackTerms()).containsExactly("日本語", "文法");
    }

    @Test
    @DisplayName("Mixed query combines FULLTEXT tokens with short/CJK fallback terms and strips operators")
    void parse_mixedAndSanitized() {
        CourseSearchQueryHelper.ParsedSearch mixed = CourseSearchQueryHelper.parse("+Japanese (N5) @kanji!");
        assertThat(mixed.booleanFullTextQuery()).isEqualTo("+Japanese* +kanji*");
        assertThat(mixed.fallbackTerms()).containsExactly("N5");
    }
}
