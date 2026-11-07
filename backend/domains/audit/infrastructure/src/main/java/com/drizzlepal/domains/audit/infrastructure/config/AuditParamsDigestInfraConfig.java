package com.drizzlepal.domains.audit.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 操作审计参数脱敏摘要工具：入参序列化 JSON，敏感键遮蔽，超长截断。
 */
public final class AuditParamsDigestInfraConfig implements InfrastructureConfig {

    /**
     * JSON 序列化器
     */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 摘要最大长度（超长截断）
     */
    private static final int MAX_LENGTH = 1024;

    /**
     * 敏感值遮蔽占位符
     */
    private static final String MASK = "***";

    /**
     * 截断后缀
     */
    private static final String TRUNCATE_SUFFIX = "...";

    /** 敏感键（小写包含匹配即遮蔽）。 */
    private static final Set<String> SENSITIVE_KEYS = Set.of("password", "token", "secret", "authorization",
            "refreshtoken", "credential");

    private AuditParamsDigestInfraConfig() {}

    /**
     * 生成入参脱敏摘要。
     *
     * @param value
     *        方法入参（数组/Map/单个值）
     * @return JSON 摘要（空参返回空串，序列化失败返回占位符）
     */
    public static String digest(Object value) {
        if (isEmptyValue(value)) {
            return "";
        }
        try {
            return truncate(OBJECT_MAPPER.writeValueAsString(maskValue(value)));
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            return "[unserializable-args]";
        }
    }

    private static boolean isEmptyValue(Object value) {
        if (value == null) {
            return true;
        }
        if (value instanceof Object[] array) {
            return array.length == 0;
        }
        return value instanceof Map<?, ?> map && map.isEmpty();
    }

    private static Object maskValue(Object value) {
        if (value instanceof String text && containsSensitiveKey(text)) {
            return MASK;
        }
        if (value instanceof Object[] array) {
            Map<Integer, Object> masked = new LinkedHashMap<>();
            for (int i = 0; i < array.length; i++) {
                masked.put(i, maskValue(array[i]));
            }
            return masked;
        }
        if (value instanceof Map<?, ?> map) {
            return maskMap(map);
        }
        return value;
    }

    private static boolean containsSensitiveKey(String text) {
        return SENSITIVE_KEYS.stream().anyMatch(text.toLowerCase()::contains);
    }

    private static Map<Object, Object> maskMap(Map<?, ?> map) {
        Map<Object, Object> masked = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Object key = entry.getKey();
            masked.put(key, isSensitiveKey(key) ? MASK : maskValue(entry.getValue()));
        }
        return masked;
    }

    private static boolean isSensitiveKey(Object key) {
        return key instanceof String text && SENSITIVE_KEYS.contains(text.toLowerCase());
    }

    private static String truncate(String json) {
        return json.length() > MAX_LENGTH ? json.substring(0, MAX_LENGTH) + TRUNCATE_SUFFIX : json;
    }
}
