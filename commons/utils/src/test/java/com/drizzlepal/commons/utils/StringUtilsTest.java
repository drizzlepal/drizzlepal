package com.drizzlepal.commons.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StringUtilsTest {

    @Test
    void isBlankShouldReturnTrueForNull() {
        assertTrue(StringUtils.isBlank(null));
    }

    @Test
    void isBlankShouldReturnTrueForEmptyString() {
        assertTrue(StringUtils.isBlank(""));
    }

    @Test
    void isBlankShouldReturnTrueForWhitespaceOnly() {
        assertTrue(StringUtils.isBlank("   "));
    }

    @Test
    void isBlankShouldReturnTrueForTabAndNewline() {
        assertTrue(StringUtils.isBlank("\t\n\r "));
    }

    @Test
    void isBlankShouldReturnFalseForNonWhitespace() {
        assertFalse(StringUtils.isBlank(" a "));
    }

    @Test
    void isBlankShouldReturnFalseForNormalText() {
        assertFalse(StringUtils.isBlank("hello"));
    }

    @Test
    void isNotBlankShouldReturnFalseForNull() {
        assertFalse(StringUtils.isNotBlank(null));
    }

    @Test
    void isNotBlankShouldReturnFalseForEmptyString() {
        assertFalse(StringUtils.isNotBlank(""));
    }

    @Test
    void isNotBlankShouldReturnFalseForWhitespaceOnly() {
        assertFalse(StringUtils.isNotBlank("   "));
    }

    @Test
    void isNotBlankShouldReturnTrueForNonWhitespace() {
        assertTrue(StringUtils.isNotBlank(" a "));
    }

    @Test
    void isNotBlankShouldReturnTrueForNormalText() {
        assertTrue(StringUtils.isNotBlank("hello"));
    }

    @Test
    void isNumberShouldThrowForNull() {
        assertThrows(NullPointerException.class, () -> StringUtils.isNumber(null));
    }

    @Test
    void isNumberShouldReturnFalseForEmptyString() {
        assertFalse(StringUtils.isNumber(""));
    }

    @Test
    void isNumberShouldReturnTrueForNumericString() {
        assertTrue(StringUtils.isNumber("12345"));
    }

    @Test
    void isNumberShouldReturnFalseForNegativeNumber() {
        assertFalse(StringUtils.isNumber("-123"));
    }

    @Test
    void isNumberShouldReturnFalseForDecimalNumber() {
        assertFalse(StringUtils.isNumber("12.34"));
    }

    @Test
    void isNumberShouldReturnFalseForMixedContent() {
        assertFalse(StringUtils.isNumber("123abc"));
    }

    @Test
    void isNumberShouldReturnFalseForLeadingZeros() {
        assertTrue(StringUtils.isNumber("00123"));
    }

    @Test
    void isChineseShouldThrowForNull() {
        assertThrows(NullPointerException.class, () -> StringUtils.isChinese(null));
    }

    @Test
    void isChineseShouldReturnFalseForEmptyString() {
        assertFalse(StringUtils.isChinese(""));
    }

    @Test
    void isChineseShouldReturnTrueForChineseCharacters() {
        assertTrue(StringUtils.isChinese("中文"));
    }

    @Test
    void isChineseShouldReturnFalseForChineseWithNumbers() {
        assertFalse(StringUtils.isChinese("中文123"));
    }

    @Test
    void isChineseShouldReturnFalseForChineseWithEnglish() {
        assertFalse(StringUtils.isChinese("中文abc"));
    }

    @Test
    void isChineseShouldReturnFalseForEnglishOnly() {
        assertFalse(StringUtils.isChinese("hello"));
    }

    @Test
    void isChineseShouldReturnFalseForPunctuation() {
        assertFalse(StringUtils.isChinese("，"));
    }

    @Test
    void isChineseShouldReturnTrueForSingleChineseCharacter() {
        assertTrue(StringUtils.isChinese("中"));
    }

}
