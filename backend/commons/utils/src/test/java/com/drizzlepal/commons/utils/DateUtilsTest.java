package com.drizzlepal.commons.utils;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DateUtilsTest {

    @Test
    void transformToShouldReturnNullWhenInputIsNull() {
        TestIo.input("date", (Object) null);
        TestIo.input("format", "yyyy-MM-dd");
        TestIo.output("result", DateUtils.transformTo(null, "yyyy-MM-dd"));
        assertNull(DateUtils.transformTo(null, "yyyy-MM-dd"));
    }

    @Test
    void transformToShouldReturnOriginalWhenFormatIsNull() {
        String date = "2024-01-15";
        TestIo.input("date", date);
        TestIo.input("format", (Object) null);
        TestIo.output("result", DateUtils.transformTo(date, null));
        assertEquals(date, DateUtils.transformTo(date, null));
    }

    @Test
    void transformToShouldReturnOriginalWhenDateIsBlank() {
        TestIo.input("date", "");
        TestIo.input("format", "yyyy-MM-dd");
        TestIo.output("result", DateUtils.transformTo("", "yyyy-MM-dd"));
        assertEquals("", DateUtils.transformTo("", "yyyy-MM-dd"));
    }

    @Test
    void transformToShouldReturnOriginalWhenFormatIsBlank() {
        String date = "2024-01-15";
        TestIo.input("date", date);
        TestIo.input("format", "");
        TestIo.output("result", DateUtils.transformTo(date, ""));
        assertEquals(date, DateUtils.transformTo(date, ""));
    }

    @Test
    void transformToShouldConvertDateStringToNumericFormat() {
        String result = DateUtils.transformTo("2024-01-15 10:30:00", "yyyy年MM月dd日");
        TestIo.input("date", "2024-01-15 10:30:00");
        TestIo.input("format", "yyyy年MM月dd日");
        TestIo.output("result", result);
        assertEquals("2024年01月15日", result);
    }

    @Test
    void transformToShouldConvertShortDateToChineseFormat() {
        String result = DateUtils.transformTo("2024-01-15", "yyyy年MM月dd日");
        TestIo.input("date", "2024-01-15");
        TestIo.input("format", "yyyy年MM月dd日");
        TestIo.output("result", result);
        assertEquals("2024年01月15日", result);
    }

    @Test
    void transformToShouldConvertToNumericFormat() {
        String result = DateUtils.transformTo("2024年01月15日", "yyyy-MM-dd");
        TestIo.input("date", "2024年01月15日");
        TestIo.input("format", "yyyy-MM-dd");
        TestIo.output("result", result);
        assertEquals("2024-01-15", result);
    }

    @Test
    void transformToShouldHandleTimeOnlyFormat() {
        String result = DateUtils.transformTo("2024-01-15 10:30:00", "HH:mm:ss");
        TestIo.input("date", "2024-01-15 10:30:00");
        TestIo.input("format", "HH:mm:ss");
        TestIo.output("result", result);
        assertEquals("10:30:00", result);
    }

    @Test
    void transformToShouldReturnOriginalForUnparseableDate() {
        String date = "not-a-date";
        TestIo.input("date", date);
        TestIo.input("format", "yyyy-MM-dd");
        TestIo.output("result", DateUtils.transformTo(date, "yyyy-MM-dd"));
        assertEquals(date, DateUtils.transformTo(date, "yyyy-MM-dd"));
    }

    @Test
    void transformToShouldReturnOriginalForGibberishInput() {
        String date = "abc123xyz";
        TestIo.input("date", date);
        TestIo.input("format", "yyyy-MM-dd");
        TestIo.output("result", DateUtils.transformTo(date, "yyyy-MM-dd"));
        assertEquals(date, DateUtils.transformTo(date, "yyyy-MM-dd"));
    }

    @Test
    void transformToShouldHandleDateOnlyString() {
        String result = DateUtils.transformTo("2024-01-15", "yyyy/MM/dd");
        TestIo.input("date", "2024-01-15");
        TestIo.input("format", "yyyy/MM/dd");
        TestIo.output("result", result);
        assertEquals("2024/01/15", result);
    }

    @Test
    void transformToShouldHandleAlreadyFormattedString() {
        String result = DateUtils.transformTo("2024-01-15 10:30:00", "yyyy-MM-dd HH:mm:ss");
        TestIo.input("date", "2024-01-15 10:30:00");
        TestIo.input("format", "yyyy-MM-dd HH:mm:ss");
        TestIo.output("result", result);
        assertEquals("2024-01-15 10:30:00", result);
    }

}
