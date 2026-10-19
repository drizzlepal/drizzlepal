package com.drizzlepal.commons.utils;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;

public class DateUtils {

    /**
     * 将日期字符串按指定格式进行转换。
     *
     * @param date
     *        日期字符串，为空时直接返回原值
     * @param format
     *        目标格式，为空时直接返回原值
     * @return 转换后的日期字符串，解析失败时返回原值
     */
    public static String transformTo(String date, String format) {
        if (StringUtils.isBlank(date) || StringUtils.isBlank(format)) {
            return date;
        }
        try {
            DateTime sourceDate = DateUtil.parse(date);
            if (sourceDate != null) {
                return DateUtil.format(sourceDate, format);
            }
        } catch (Exception e) {
        }
        DateTime parsed = tryStrictParse(date);
        if (parsed != null) {
            try {
                return DateUtil.format(parsed, format);
            } catch (Exception e) {
                return date;
            }
        }
        return date;
    }

    private static DateTime tryStrictParse(String date) {
        try {
            return DateUtil.parse(date, "yyyy-MM-dd");
        } catch (Exception e) {
        }
        return null;
    }

}
