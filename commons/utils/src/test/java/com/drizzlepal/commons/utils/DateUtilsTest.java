package com.drizzlepal.commons.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DateUtilsTest {

    @Test
    void transformToShouldReturnNullWhenInputIsNull() {
        assertNull(DateUtils.transformTo(null, "yyyy-MM-dd"));
    }

    @Test
    void transformToShouldReturnOriginalWhenFormatIsNull() {
        String date = "2024-01-15";
        assertEquals(date, DateUtils.transformTo(date, null));
    }

    @Test
    void transformToShouldReturnOriginalWhenDateIsBlank() {
        assertEquals("", DateUtils.transformTo("", "yyyy-MM-dd"));
    }

    @Test
    void transformToShouldReturnOriginalWhenFormatIsBlank() {
        String date = "2024-01-15";
        assertEquals(date, DateUtils.transformTo(date, ""));
    }

    @Test
    void transformToShouldConvertDateStringToNumericFormat() {
        String result = DateUtils.transformTo("2024-01-15 10:30:00", "yyyy年MM月dd日");
        assertEquals("2024年01月15日", result);
    }

    @Test
    void transformToShouldConvertShortDateToChineseFormat() {
        String result = DateUtils.transformTo("2024-01-15", "yyyy年MM月dd日");
        assertEquals("2024年01月15日", result);
    }

    @Test
    void transformToShouldConvertToNumericFormat() {
        String result = DateUtils.transformTo("2024年01月15日", "yyyy-MM-dd");
        assertEquals("2024-01-15", result);
    }

    @Test
    void transformToShouldHandleTimeOnlyFormat() {
        String result = DateUtils.transformTo("2024-01-15 10:30:00", "HH:mm:ss");
        assertEquals("10:30:00", result);
    }

    @Test
    void transformToShouldReturnOriginalForUnparseableDate() {
        String date = "not-a-date";
        assertEquals(date, DateUtils.transformTo(date, "yyyy-MM-dd"));
    }

    @Test
    void transformToShouldReturnOriginalForGibberishInput() {
        String date = "abc123xyz";
        assertEquals(date, DateUtils.transformTo(date, "yyyy-MM-dd"));
    }

    @Test
    void transformToShouldHandleDateOnlyString() {
        String result = DateUtils.transformTo("2024-01-15", "yyyy/MM/dd");
        assertEquals("2024/01/15", result);
    }

    @Test
    void transformToShouldHandleAlreadyFormattedString() {
        String result = DateUtils.transformTo("2024-01-15 10:30:00", "yyyy-MM-dd HH:mm:ss");
        assertEquals("2024-01-15 10:30:00", result);
    }

}
