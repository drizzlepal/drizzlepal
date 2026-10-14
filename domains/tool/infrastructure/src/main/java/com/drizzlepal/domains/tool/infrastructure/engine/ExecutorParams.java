package com.drizzlepal.domains.tool.infrastructure.engine;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.drizzlepal.domains.tool.domain.exception.ToolExecutionException;

/** 执行器参数读取工具：统一从参数 Map 中安全取值。 */
final class ExecutorParams {

    private ExecutorParams() { }

    /**
     * 取字符串参数。
     *
     * @param params
     *        参数
     * @param key
     *        键
     * @return 字符串值，缺失返回 null
     */
    static String str(Map<String, Object> params, String key) {
        Object value = params.get(key);
        return value == null ? null : String.valueOf(value);
    }

    /**
     * 取必填字符串参数，缺失抛异常。
     *
     * @param params
     *        参数
     * @param key
     *        键
     * @param label
     *        参数中文名（用于报错）
     * @return 字符串值
     */
    static String requireStr(Map<String, Object> params, String key, String label) {
        String value = str(params, key);
        if (value == null || value.isBlank()) {
            throw new ToolExecutionException(label + "不能为空");
        }
        return value;
    }

    /**
     * 取字符集，默认 UTF-8。
     *
     * @param params
     *        参数
     * @return 字符集
     */
    static Charset charset(Map<String, Object> params) {
        String name = str(params, "charset");
        if (name == null || name.isBlank()) {
            return StandardCharsets.UTF_8;
        }
        return Charset.forName(name);
    }

    /**
     * 取整型参数。
     *
     * @param params
     *        参数
     * @param key
     *        键
     * @param defaultValue
     *        默认值
     * @return 整型值
     */
    static int intVal(Map<String, Object> params, String key, int defaultValue) {
        Object value = params.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    /**
     * 取小写动作参数（encode/decode 等）。
     *
     * @param params
     *        参数
     * @param defaultValue
     *        默认值
     * @return 动作
     */
    static String action(Map<String, Object> params, String defaultValue) {
        String value = str(params, "action");
        return value == null || value.isBlank() ? defaultValue : value.trim().toLowerCase();
    }

}
