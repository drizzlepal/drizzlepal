package com.drizzlepal.commons.utils;

public class DateFormatPool {

    // ============ 单一粒度(6个,中文) ============
    public static final String DATE_FORMAT_YEAR = "yyyy年";
    public static final String DATE_FORMAT_MONTH = "MM月";
    public static final String DATE_FORMAT_DAY = "dd日";
    public static final String DATE_FORMAT_HOUR = "HH时";
    public static final String DATE_FORMAT_MINUTE = "mm分";
    public static final String DATE_FORMAT_SECOND = "ss秒";
    // ============ 两级组合(5个,中文) ============
    public static final String DATE_FORMAT_YEAR_MONTH = "yyyy年MM月";
    public static final String DATE_FORMAT_MONTH_DAY = "MM月dd日";
    public static final String DATE_FORMAT_DAY_HOUR = "dd日HH时";
    public static final String DATE_FORMAT_HOUR_MINUTE = "HH时mm分";
    public static final String DATE_FORMAT_MINUTE_SECOND = "mm分ss秒";
    // ============ 三级组合(4个,中文) ============
    public static final String DATE_FORMAT_YEAR_MONTH_DAY = "yyyy年MM月dd日";
    public static final String DATE_FORMAT_MONTH_DAY_HOUR = "MM月dd日HH时";
    public static final String DATE_FORMAT_DAY_HOUR_MINUTE = "dd日HH时mm分";
    public static final String DATE_FORMAT_HOUR_MINUTE_SECOND = "HH时mm分ss秒";
    // ============ 四级组合(3个,中文) ============
    public static final String DATE_FORMAT_YEAR_MONTH_DAY_HOUR = "yyyy年MM月dd日HH时";
    public static final String DATE_FORMAT_MONTH_DAY_HOUR_MINUTE = "MM月dd日HH时mm分";
    public static final String DATE_FORMAT_DAY_HOUR_MINUTE_SECOND = "dd日HH时mm分ss秒";
    // ============ 五级组合(2个,中文) ============
    public static final String DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE = "yyyy年MM月dd日HH时mm分";
    public static final String DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_SECOND = "MM月dd日HH时mm分ss秒";
    // ============ 六级(全量,1个,中文) ============
    public static final String DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND = "yyyy年MM月dd日HH时mm分ss秒";

    // ============================================================
    // 以下为数字格式(无中文汉字),日期部分用 "-" 分隔、时间部分用 ":" 分隔、
    // 日期与时间之间用空格分隔，结构与上面中文命名一一对应
    // ============================================================

    // ============ 单一粒度(6个,数字) ============
    public static final String DATE_FORMAT_YEAR_NUM = "yyyy";
    public static final String DATE_FORMAT_MONTH_NUM = "MM";
    public static final String DATE_FORMAT_DAY_NUM = "dd";
    public static final String DATE_FORMAT_HOUR_NUM = "HH";
    public static final String DATE_FORMAT_MINUTE_NUM = "mm";
    public static final String DATE_FORMAT_SECOND_NUM = "ss";
    // ============ 两级组合(5个,数字) ============
    public static final String DATE_FORMAT_YEAR_MONTH_NUM = "yyyy-MM";
    public static final String DATE_FORMAT_MONTH_DAY_NUM = "MM-dd";
    public static final String DATE_FORMAT_DAY_HOUR_NUM = "dd HH";
    public static final String DATE_FORMAT_HOUR_MINUTE_NUM = "HH:mm";
    public static final String DATE_FORMAT_MINUTE_SECOND_NUM = "mm:ss";
    // ============ 三级组合(4个,数字) ============
    public static final String DATE_FORMAT_YEAR_MONTH_DAY_NUM = "yyyy-MM-dd";
    public static final String DATE_FORMAT_MONTH_DAY_HOUR_NUM = "MM-dd HH";
    public static final String DATE_FORMAT_DAY_HOUR_MINUTE_NUM = "dd HH:mm";
    public static final String DATE_FORMAT_HOUR_MINUTE_SECOND_NUM = "HH:mm:ss";
    // ============ 四级组合(3个,数字) ============
    public static final String DATE_FORMAT_YEAR_MONTH_DAY_HOUR_NUM = "yyyy-MM-dd HH";
    public static final String DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_NUM = "MM-dd HH:mm";
    public static final String DATE_FORMAT_DAY_HOUR_MINUTE_SECOND_NUM = "dd HH:mm:ss";
    // ============ 五级组合(2个,数字) ============
    public static final String DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_NUM = "yyyy-MM-dd HH:mm";
    public static final String DATE_FORMAT_MONTH_DAY_HOUR_MINUTE_SECOND_NUM = "MM-dd HH:mm:ss";
    // ============ 六级(全量,1个,数字) ============
    public static final String DATE_FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND_NUM = "yyyy-MM-dd HH:mm:ss";

}
