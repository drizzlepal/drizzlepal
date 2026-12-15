package com.drizzlepal.flink.audit.sink;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.flink.api.common.serialization.SerializationSchema;

/**
 * JSON 序列化工具。
 *
 * <p>Sink 侧统一使用本工具把 {@code AuditMetrics}/{@code AuditAlert} 序列化为 JSON 字节数组，
 * 供 Kafka 主题与 MySQL 指标列写入；ObjectMapper 为线程安全单例，避免每条记录重复构造。</p>
 */
public final class JsonSerializers {

    /** JSON 序列化器。 */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 工具类禁止实例化。
     */
    private JsonSerializers() {
    }

    /**
     * 构造通用 JSON 序列化 Schema。
     *
     * @param <T> 元素类型
     * @return JSON 序列化 Schema
     */
    public static <T> SerializationSchema<T> json() {
        return new SerializationSchema<T>() {

            /** 序列化版本号。 */
            private static final long serialVersionUID = 1L;

            @Override
            public byte[] serialize(T element) {
                return toJsonBytes(element);
            }
        };
    }

    /**
     * 把对象序列化为 JSON 字节数组。
     *
     * @param value 待序列化对象
     * @return JSON 字节数组
     */
    public static byte[] toJsonBytes(Object value) {
        try {
            return MAPPER.writeValueAsBytes(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("审计数据 JSON 序列化失败", e);
        }
    }

    /**
     * 把对象序列化为 JSON 字符串。
     *
     * @param value 待序列化对象
     * @return JSON 字符串
     */
    public static String toJson(Object value) {
        return new String(toJsonBytes(value), java.nio.charset.StandardCharsets.UTF_8);
    }
}
