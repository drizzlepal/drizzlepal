package com.drizzlepal.commons.utils;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class StringUtilsTest {

    @Test
    void isBlankShouldReturnTrueForNull() {
        TestIo.input("input", (Object) null);
        TestIo.output("isBlank", StringUtils.isBlank(null));
        assertTrue(StringUtils.isBlank(null));
    }

    @Test
    void isBlankShouldReturnTrueForEmptyString() {
        TestIo.input("input", "");
        TestIo.output("isBlank", StringUtils.isBlank(""));
        assertTrue(StringUtils.isBlank(""));
    }

    @Test
    void isBlankShouldReturnTrueForWhitespaceOnly() {
        TestIo.input("input", "   ");
        TestIo.output("isBlank", StringUtils.isBlank("   "));
        assertTrue(StringUtils.isBlank("   "));
    }

    @Test
    void isBlankShouldReturnTrueForTabAndNewline() {
        TestIo.input("input", "\t\n\r ");
        TestIo.output("isBlank", StringUtils.isBlank("\t\n\r "));
        assertTrue(StringUtils.isBlank("\t\n\r "));
    }

    @Test
    void isBlankShouldReturnFalseForNonWhitespace() {
        TestIo.input("input", " a ");
        TestIo.output("isBlank", StringUtils.isBlank(" a "));
        assertFalse(StringUtils.isBlank(" a "));
    }

    @Test
    void isBlankShouldReturnFalseForNormalText() {
        TestIo.input("input", "hello");
        TestIo.output("isBlank", StringUtils.isBlank("hello"));
        assertFalse(StringUtils.isBlank("hello"));
    }

    @Test
    void isNotBlankShouldReturnFalseForNull() {
        TestIo.input("input", (Object) null);
        TestIo.output("isNotBlank", StringUtils.isNotBlank(null));
        assertFalse(StringUtils.isNotBlank(null));
    }

    @Test
    void isNotBlankShouldReturnFalseForEmptyString() {
        TestIo.input("input", "");
        TestIo.output("isNotBlank", StringUtils.isNotBlank(""));
        assertFalse(StringUtils.isNotBlank(""));
    }

    @Test
    void isNotBlankShouldReturnFalseForWhitespaceOnly() {
        TestIo.input("input", "   ");
        TestIo.output("isNotBlank", StringUtils.isNotBlank("   "));
        assertFalse(StringUtils.isNotBlank("   "));
    }

    @Test
    void isNotBlankShouldReturnTrueForNonWhitespace() {
        TestIo.input("input", " a ");
        TestIo.output("isNotBlank", StringUtils.isNotBlank(" a "));
        assertTrue(StringUtils.isNotBlank(" a "));
    }

    @Test
    void isNotBlankShouldReturnTrueForNormalText() {
        TestIo.input("input", "hello");
        TestIo.output("isNotBlank", StringUtils.isNotBlank("hello"));
        assertTrue(StringUtils.isNotBlank("hello"));
    }

    @Test
    void isNumberShouldThrowForNull() {
        TestIo.input("input", (Object) null);
        TestIo.output("exception", NullPointerException.class.getSimpleName());
        assertThrows(NullPointerException.class, () -> StringUtils.isNumber(null));
    }

    @Test
    void isNumberShouldReturnFalseForEmptyString() {
        TestIo.input("input", "");
        TestIo.output("isNumber", StringUtils.isNumber(""));
        assertFalse(StringUtils.isNumber(""));
    }

    @Test
    void isNumberShouldReturnTrueForNumericString() {
        TestIo.input("input", "12345");
        TestIo.output("isNumber", StringUtils.isNumber("12345"));
        assertTrue(StringUtils.isNumber("12345"));
    }

    @Test
    void isNumberShouldReturnFalseForNegativeNumber() {
        TestIo.input("input", "-123");
        TestIo.output("isNumber", StringUtils.isNumber("-123"));
        assertFalse(StringUtils.isNumber("-123"));
    }

    @Test
    void isNumberShouldReturnFalseForDecimalNumber() {
        TestIo.input("input", "12.34");
        TestIo.output("isNumber", StringUtils.isNumber("12.34"));
        assertFalse(StringUtils.isNumber("12.34"));
    }

    @Test
    void isNumberShouldReturnFalseForMixedContent() {
        TestIo.input("input", "123abc");
        TestIo.output("isNumber", StringUtils.isNumber("123abc"));
        assertFalse(StringUtils.isNumber("123abc"));
    }

    @Test
    void isNumberShouldReturnFalseForLeadingZeros() {
        TestIo.input("input", "00123");
        TestIo.output("isNumber", StringUtils.isNumber("00123"));
        assertTrue(StringUtils.isNumber("00123"));
    }

    @Test
    void isChineseShouldThrowForNull() {
        TestIo.input("input", (Object) null);
        TestIo.output("exception", NullPointerException.class.getSimpleName());
        assertThrows(NullPointerException.class, () -> StringUtils.isChinese(null));
    }

    @Test
    void isChineseShouldReturnFalseForEmptyString() {
        TestIo.input("input", "");
        TestIo.output("isChinese", StringUtils.isChinese(""));
        assertFalse(StringUtils.isChinese(""));
    }

    @Test
    void isChineseShouldReturnTrueForChineseCharacters() {
        TestIo.input("input", "中文");
        TestIo.output("isChinese", StringUtils.isChinese("中文"));
        assertTrue(StringUtils.isChinese("中文"));
    }

    @Test
    void isChineseShouldReturnFalseForChineseWithNumbers() {
        TestIo.input("input", "中文123");
        TestIo.output("isChinese", StringUtils.isChinese("中文123"));
        assertFalse(StringUtils.isChinese("中文123"));
    }

    @Test
    void isChineseShouldReturnFalseForChineseWithEnglish() {
        TestIo.input("input", "中文abc");
        TestIo.output("isChinese", StringUtils.isChinese("中文abc"));
        assertFalse(StringUtils.isChinese("中文abc"));
    }

    @Test
    void isChineseShouldReturnFalseForEnglishOnly() {
        TestIo.input("input", "hello");
        TestIo.output("isChinese", StringUtils.isChinese("hello"));
        assertFalse(StringUtils.isChinese("hello"));
    }

    @Test
    void isChineseShouldReturnFalseForPunctuation() {
        TestIo.input("input", "，");
        TestIo.output("isChinese", StringUtils.isChinese("，"));
        assertFalse(StringUtils.isChinese("，"));
    }

    @Test
    void isChineseShouldReturnTrueForSingleChineseCharacter() {
        TestIo.input("input", "中");
        TestIo.output("isChinese", StringUtils.isChinese("中"));
        assertTrue(StringUtils.isChinese("中"));
    }

}
