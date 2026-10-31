package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 执行器参数读取工具：统一从参数 Map 中安全取值。 */
final class ExecutorParamsDomainInfraPort implements InfrastructurePort {

    private ExecutorParamsDomainInfraPort() {}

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
            throw new ToolExecutionExceptionDomainException(label + "不能为空");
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
     * 取枚举型字符串参数（白名单校验，忽略大小写）。
     *
     * @param params
     *        参数
     * @param key
     *        键
     * @param defaultValue
     *        缺省值
     * @param allowed
     *        允许值
     * @return 标准形式允许值（与 allowed 中的写法一致）
     */
    static String choice(Map<String, Object> params, String key, String defaultValue, String... allowed) {
        String value = str(params, key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        String trimmed = value.trim();
        for (String candidate : allowed) {
            if (candidate.equalsIgnoreCase(trimmed)) {
                return candidate;
            }
        }
        throw new ToolExecutionExceptionDomainException(
                "参数 " + key + " 不支持: " + trimmed + "，允许: " + String.join("/", allowed));
    }

    /**
     * 取十六进制字节参数（如 IV），缺失返回 null。
     *
     * @param params
     *        参数
     * @param key
     *        键
     * @param lenBytes
     *        要求的字节长度
     * @param label
     *        参数中文名（用于报错）
     * @return 字节值；参数缺失或空白返回 null
     */
    static byte[] hexOrNull(Map<String, Object> params, String key, int lenBytes, String label) {
        String value = str(params, key);
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() != lenBytes * 2 || !trimmed.matches("[0-9a-fA-F]+")) {
            throw new ToolExecutionExceptionDomainException(
                    label + " 必须是 " + lenBytes + " 字节十六进制（" + lenBytes * 2 + " 个字符）");
        }
        byte[] bytes = new byte[lenBytes];
        for (int i = 0; i < lenBytes; i++) {
            bytes[i] = (byte) Integer.parseInt(trimmed.substring(i * 2, i * 2 + 2), 16);
        }
        return bytes;
    }

    /**
     * 字节数组转十六进制字符串。
     *
     * @param bytes
     *        字节数组
     * @return 小写十六进制字符串
     */
    static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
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
