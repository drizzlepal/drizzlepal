package com.drizzlepal.commons.utils;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;

public class DateUtils {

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
