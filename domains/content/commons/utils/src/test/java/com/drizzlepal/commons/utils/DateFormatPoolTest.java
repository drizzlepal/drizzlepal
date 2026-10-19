package com.drizzlepal.commons.utils;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DateFormatPoolTest {

    @Test
    void allChineseFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("year", DateFormatPool.DATE_FORMAT_YEAR);
        TestIo.output("month", DateFormatPool.DATE_FORMAT_MONTH);
        TestIo.output("day", DateFormatPool.DATE_FORMAT_DAY);
        TestIo.output("hour", DateFormatPool.DATE_FORMAT_HOUR);
        TestIo.output("minute", DateFormatPool.DATE_FORMAT_MINUTE);
        TestIo.output("second", DateFormatPool.DATE_FORMAT_SECOND);
        assertEquals("yyyy年", DateFormatPool.DATE_FORMAT_YEAR);
        assertEquals("MM月", DateFormatPool.DATE_FORMAT_MONTH);
        assertEquals("dd日", DateFormatPool.DATE_FORMAT_DAY);
        assertEquals("HH时", DateFormatPool.DATE_FORMAT_HOUR);
        assertEquals("mm分", DateFormatPool.DATE_FORMAT_MINUTE);
        assertEquals("ss秒", DateFormatPool.DATE_FORMAT_SECOND);
    }

    @Test
    void twoLevelChineseFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("yearMonth", DateFormatPool.DATE_FORMAT_YEAR_MONTH);
        TestIo.output("monthDay", DateFormatPool.DATE_FORMAT_MONTH_DAY);
        TestIo.output("dayHour", DateFormatPool.DATE_FORMAT_DAY_HOUR);
        TestIo.output("hourMinute", DateFormatPool.DATE_FORMAT_HOUR_MINUTE);
        TestIo.output("minuteSecond", DateFormatPool.DATE_FORMAT_MINUTE_SECOND);
        assertEquals("yyyy年MM月", DateFormatPool.DATE_FORMAT_YEAR_MONTH);
        assertEquals("MM月dd日", DateFormatPool.DATE_FORMAT_MONTH_DAY);
        assertEquals("dd日HH时", DateFormatPool.DATE_FORMAT_DAY_HOUR);
        assertEquals("HH时mm分", DateFormatPool.DATE_FORMAT_HOUR_MINUTE);
        assertEquals("mm分ss秒", DateFormatPool.DATE_FORMAT_MINUTE_SECOND);
    }

    @Test
    void threeLevelChineseFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("yearMonthDay", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY);
        TestIo.output("monthDayHour", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR);
        TestIo.output("dayHourMinute", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE);
        TestIo.output("hourMinuteSecond", DateFormatPool.DATE_FORMAT_HOUR_MINUTE_SECOND);
        assertEquals("yyyy年MM月dd日", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY);
        assertEquals("MM月dd日HH时", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR);
        assertEquals("dd日HH时mm分", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE);
        assertEquals("HH时mm分ss秒", DateFormatPool.DATE_FORMAT_HOUR_MINUTE_SECOND);
    }

    @Test
    void fourLevelChineseFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("yearMonthDayHour", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR);
        TestIo.output("monthDayHourMinute", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE);
        TestIo.output("dayHourMinuteSecond", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE_SECOND);
        assertEquals("yyyy年MM月dd日HH时", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR);
        assertEquals("MM月dd日HH时mm分", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE);
        assertEquals("dd日HH时mm分ss秒", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE_SECOND);
    }

    @Test
    void fiveLevelChineseFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("yearMonthDayHourMinute", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE);
        TestIo.output("monthDayHourMinuteSecond", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_SECOND);
        assertEquals("yyyy年MM月dd日HH时mm分", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE);
        assertEquals("MM月dd日HH时mm分ss秒", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_SECOND);
    }

    @Test
    void fullChineseFormatShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("full", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND);
        assertEquals("yyyy年MM月dd日HH时mm分ss秒", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND);
    }

    @Test
    void singleNumericFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("year", DateFormatPool.DATE_FORMAT_YEAR_NUM);
        TestIo.output("month", DateFormatPool.DATE_FORMAT_MONTH_NUM);
        TestIo.output("day", DateFormatPool.DATE_FORMAT_DAY_NUM);
        TestIo.output("hour", DateFormatPool.DATE_FORMAT_HOUR_NUM);
        TestIo.output("minute", DateFormatPool.DATE_FORMAT_MINUTE_NUM);
        TestIo.output("second", DateFormatPool.DATE_FORMAT_SECOND_NUM);
        assertEquals("yyyy", DateFormatPool.DATE_FORMAT_YEAR_NUM);
        assertEquals("MM", DateFormatPool.DATE_FORMAT_MONTH_NUM);
        assertEquals("dd", DateFormatPool.DATE_FORMAT_DAY_NUM);
        assertEquals("HH", DateFormatPool.DATE_FORMAT_HOUR_NUM);
        assertEquals("mm", DateFormatPool.DATE_FORMAT_MINUTE_NUM);
        assertEquals("ss", DateFormatPool.DATE_FORMAT_SECOND_NUM);
    }

    @Test
    void twoLevelNumericFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("yearMonth", DateFormatPool.DATE_FORMAT_YEAR_MONTH_NUM);
        TestIo.output("monthDay", DateFormatPool.DATE_FORMAT_MONTH_DAY_NUM);
        TestIo.output("dayHour", DateFormatPool.DATE_FORMAT_DAY_HOUR_NUM);
        TestIo.output("hourMinute", DateFormatPool.DATE_FORMAT_HOUR_MINUTE_NUM);
        TestIo.output("minuteSecond", DateFormatPool.DATE_FORMAT_MINUTE_SECOND_NUM);
        assertEquals("yyyy-MM", DateFormatPool.DATE_FORMAT_YEAR_MONTH_NUM);
        assertEquals("MM-dd", DateFormatPool.DATE_FORMAT_MONTH_DAY_NUM);
        assertEquals("dd HH", DateFormatPool.DATE_FORMAT_DAY_HOUR_NUM);
        assertEquals("HH:mm", DateFormatPool.DATE_FORMAT_HOUR_MINUTE_NUM);
        assertEquals("mm:ss", DateFormatPool.DATE_FORMAT_MINUTE_SECOND_NUM);
    }

    @Test
    void threeLevelNumericFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("yearMonthDay", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_NUM);
        TestIo.output("monthDayHour", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_NUM);
        TestIo.output("dayHourMinute", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE_NUM);
        TestIo.output("hourMinuteSecond", DateFormatPool.DATE_FORMAT_HOUR_MINUTE_SECOND_NUM);
        assertEquals("yyyy-MM-dd", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_NUM);
        assertEquals("MM-dd HH", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_NUM);
        assertEquals("dd HH:mm", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE_NUM);
        assertEquals("HH:mm:ss", DateFormatPool.DATE_FORMAT_HOUR_MINUTE_SECOND_NUM);
    }

    @Test
    void fourLevelNumericFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("yearMonthDayHour", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_NUM);
        TestIo.output("monthDayHourMinute", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_NUM);
        TestIo.output("dayHourMinuteSecond", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE_SECOND_NUM);
        assertEquals("yyyy-MM-dd HH", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_NUM);
        assertEquals("MM-dd HH:mm", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_NUM);
        assertEquals("dd HH:mm:ss", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE_SECOND_NUM);
    }

    @Test
    void fiveLevelNumericFormatsShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("yearMonthDayHourMinute", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_NUM);
        TestIo.output("monthDayHourMinuteSecond", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_SECOND_NUM);
        assertEquals("yyyy-MM-dd HH:mm", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_NUM);
        assertEquals("MM-dd HH:mm:ss", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_SECOND_NUM);
    }

    @Test
    void fullNumericFormatShouldBeDefined() {
        // 纯常量断言，无输入
        TestIo.output("full", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND_NUM);
        assertEquals("yyyy-MM-dd HH:mm:ss", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND_NUM);
    }

    @Test
    void totalConstantCountShouldBe42() {
        // 纯常量断言，无输入
        TestIo.output("constantCount", DateFormatPool.class.getFields().length);
        assertEquals(42, DateFormatPool.class.getFields().length);
    }

}
