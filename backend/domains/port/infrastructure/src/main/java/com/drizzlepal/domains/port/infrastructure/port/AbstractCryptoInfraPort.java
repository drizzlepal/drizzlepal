package com.drizzlepal.domains.port.infrastructure.port;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Base64;
import java.util.Collections;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.domain.port.PortDomainPort;

import jakarta.annotation.Nonnull;

/**
 * 加密端口抽象基类：提供通用的编解码工具与结果封装。
 */
@Component
public abstract  class AbstractCryptoInfraPort implements PortDomainPort, InfrastructurePort {

    /**
     * 成功结果包装。
     */
    protected static Map<String, Object> success(Object data) {
        return Collections.singletonMap("data", data);
    }

    /**
     * 成功结果包装（多字段）。
     */
    protected static Map<String, Object> success(Map<String, Object> data) {
        return data;
    }

    /**
     * 失败结果包装（抛异常由上层统一处理，此处仅为语义完整）。
     */
    protected static void fail(String errorCode, String message, String details) {
        throw new PortExecutionExceptionDomainException(errorCode, message, details);
    }

    /**
     * Base64 编码。
     */
    protected String encodeBase64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    /**
     * Base64 解码。
     */
    protected byte[] decodeBase64(@Nonnull String base64) {
        return Base64.getDecoder().decode(base64);
    }

    /**
     * Hex 编码。
     */
    protected String encodeHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * Hex 解码。
     */
    protected byte[] decodeHex(@Nonnull String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4) + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    /**
     * 从配置中获取字符串值，支持 Base64/Hex 自动识别。
     */
    protected byte[] getBytesFromConfig(Map<String, Object> config, String key, String encoding) {
        Object value = config.get(key);
        if (value == null) {
            return null;
        }
        String str = value.toString();
        if ("base64".equalsIgnoreCase(encoding)) {
            return decodeBase64(str);
        } else if ("hex".equalsIgnoreCase(encoding)) {
            return decodeHex(str);
        }
        // 默认按 UTF-8 字符串
        return str.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * 从配置中获取字符串值。
     */
    protected String getStringFromConfig(Map<String, Object> config, String key) {
        Object value = config.get(key);
        return value != null ? value.toString() : null;
    }

    /**
     * 从配置中获取整数值。
     */
    protected Integer getIntegerFromConfig(Map<String, Object> config, String key) {
        Object value = config.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }
}