package com.drizzlepal.commons.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DateFormatPoolTest {

    @Test
    void allChineseFormatsShouldBeDefined() {
        assertEquals("yyyy年", DateFormatPool.DATE_FORMAT_YEAR);
        assertEquals("MM月", DateFormatPool.DATE_FORMAT_MONTH);
        assertEquals("dd日", DateFormatPool.DATE_FORMAT_DAY);
        assertEquals("HH时", DateFormatPool.DATE_FORMAT_HOUR);
        assertEquals("mm分", DateFormatPool.DATE_FORMAT_MINUTE);
        assertEquals("ss秒", DateFormatPool.DATE_FORMAT_SECOND);
    }

    @Test
    void twoLevelChineseFormatsShouldBeDefined() {
        assertEquals("yyyy年MM月", DateFormatPool.DATE_FORMAT_YEAR_MONTH);
        assertEquals("MM月dd日", DateFormatPool.DATE_FORMAT_MONTH_DAY);
        assertEquals("dd日HH时", DateFormatPool.DATE_FORMAT_DAY_HOUR);
        assertEquals("HH时mm分", DateFormatPool.DATE_FORMAT_HOUR_MINUTE);
        assertEquals("mm分ss秒", DateFormatPool.DATE_FORMAT_MINUTE_SECOND);
    }

    @Test
    void threeLevelChineseFormatsShouldBeDefined() {
        assertEquals("yyyy年MM月dd日", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY);
        assertEquals("MM月dd日HH时", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR);
        assertEquals("dd日HH时mm分", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE);
        assertEquals("HH时mm分ss秒", DateFormatPool.DATE_FORMAT_HOUR_MINUTE_SECOND);
    }

    @Test
    void fourLevelChineseFormatsShouldBeDefined() {
        assertEquals("yyyy年MM月dd日HH时", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR);
        assertEquals("MM月dd日HH时mm分", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE);
        assertEquals("dd日HH时mm分ss秒", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE_SECOND);
    }

    @Test
    void fiveLevelChineseFormatsShouldBeDefined() {
        assertEquals("yyyy年MM月dd日HH时mm分", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE);
        assertEquals("MM月dd日HH时mm分ss秒", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_SECOND);
    }

    @Test
    void fullChineseFormatShouldBeDefined() {
        assertEquals("yyyy年MM月dd日HH时mm分ss秒", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND);
    }

    @Test
    void singleNumericFormatsShouldBeDefined() {
        assertEquals("yyyy", DateFormatPool.DATE_FORMAT_YEAR_NUM);
        assertEquals("MM", DateFormatPool.DATE_FORMAT_MONTH_NUM);
        assertEquals("dd", DateFormatPool.DATE_FORMAT_DAY_NUM);
        assertEquals("HH", DateFormatPool.DATE_FORMAT_HOUR_NUM);
        assertEquals("mm", DateFormatPool.DATE_FORMAT_MINUTE_NUM);
        assertEquals("ss", DateFormatPool.DATE_FORMAT_SECOND_NUM);
    }

    @Test
    void twoLevelNumericFormatsShouldBeDefined() {
        assertEquals("yyyy-MM", DateFormatPool.DATE_FORMAT_YEAR_MONTH_NUM);
        assertEquals("MM-dd", DateFormatPool.DATE_FORMAT_MONTH_DAY_NUM);
        assertEquals("dd HH", DateFormatPool.DATE_FORMAT_DAY_HOUR_NUM);
        assertEquals("HH:mm", DateFormatPool.DATE_FORMAT_HOUR_MINUTE_NUM);
        assertEquals("mm:ss", DateFormatPool.DATE_FORMAT_MINUTE_SECOND_NUM);
    }

    @Test
    void threeLevelNumericFormatsShouldBeDefined() {
        assertEquals("yyyy-MM-dd", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_NUM);
        assertEquals("MM-dd HH", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_NUM);
        assertEquals("dd HH:mm", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE_NUM);
        assertEquals("HH:mm:ss", DateFormatPool.DATE_FORMAT_HOUR_MINUTE_SECOND_NUM);
    }

    @Test
    void fourLevelNumericFormatsShouldBeDefined() {
        assertEquals("yyyy-MM-dd HH", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_NUM);
        assertEquals("MM-dd HH:mm", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_NUM);
        assertEquals("dd HH:mm:ss", DateFormatPool.DATE_FORMAT_DAY_HOUR_MINUTE_SECOND_NUM);
    }

    @Test
    void fiveLevelNumericFormatsShouldBeDefined() {
        assertEquals("yyyy-MM-dd HH:mm", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_NUM);
        assertEquals("MM-dd HH:mm:ss", DateFormatPool.DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_SECOND_NUM);
    }

    @Test
    void fullNumericFormatShouldBeDefined() {
        assertEquals("yyyy-MM-dd HH:mm:ss", DateFormatPool.DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND_NUM);
    }

    @Test
    void totalConstantCountShouldBe42() {
        assertEquals(42, DateFormatPool.class.getFields().length);
    }

}
