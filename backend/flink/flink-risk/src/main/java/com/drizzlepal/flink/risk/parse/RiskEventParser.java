package com.drizzlepal.flink.risk.parse;

import com.drizzlepal.flink.risk.model.RiskEvent;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.Optional;

/**
 * 风控事件 JSON 解析器：纯静态工具，便于单元测试与算子复用。
 *
 * <p>解析策略：容忍未知字段（上游事件模型演进不影响作业）、忽略空值属性；
 * 任何格式错误、空串或 {@code null} 均返回 {@link Optional#empty()} 并记录告警日志，
 * 由调用方（{@code EventNormalizer}）决定丢弃策略。
 */
public final class RiskEventParser {

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(RiskEventParser.class);

    /** 日志中打印原始报文的最大长度。 */
    private static final int MAX_LOG_PAYLOAD = 256;

    /** 共享的 Jackson 映射器（线程安全，静态复用）。 */
    private static final ObjectMapper MAPPER = createMapper();

    private RiskEventParser() {
    }

    /**
     * 创建解析器使用的 Jackson 映射器：容忍未知字段、忽略 null 字段。
     *
     * @return 配置完成的映射器
     */
    public static ObjectMapper createMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        mapper.disable(DeserializationFeature.FAIL_ON_INVALID_SUBTYPE);
        return mapper;
    }

    /**
     * 获取共享映射器，供 sink 序列化等场景复用。
     *
     * @return 共享的 Jackson 映射器
     */
    public static ObjectMapper mapper() {
        return MAPPER;
    }

    /**
     * 把 JSON 报文解析为风控事件。
     *
     * @param json Kafka 中的 JSON 报文
     * @return 解析成功返回事件，空报文或格式错误返回空 Optional
     */
    public static Optional<RiskEvent> parse(String json) {
        if (json == null || json.isBlank()) {
            return Optional.empty();
        }
        try {
            RiskEvent event = MAPPER.readValue(json, RiskEvent.class);
            if (event == null) {
                return Optional.empty();
            }
            return Optional.of(normalize(event));
        } catch (Exception e) {
            LOG.warn("风控事件解析失败，已丢弃：{}，原因：{}", truncate(json), e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * 归一化事件：补齐事件类型、事件时间与用户标识，避免下游 keyBy 出现空键。
     *
     * @param event 原始事件
     * @return 归一化后的事件（原地修改并返回）
     */
    public static RiskEvent normalize(RiskEvent event) {
        if (event.getEventType() == null || event.getEventType().isBlank()) {
            event.setEventType("UNKNOWN");
        } else {
            event.setEventType(event.getEventType().trim().toUpperCase(Locale.ROOT));
        }
        if (event.getTsMs() <= 0L) {
            event.setTsMs(System.currentTimeMillis());
        }
        if (event.getUserId() == null || event.getUserId().isBlank()) {
            event.setUserId("anonymous");
        }
        if (event.getEventId() == null || event.getEventId().isBlank()) {
            event.setEventId("evt-" + event.getUserId() + "-" + event.getTsMs());
        }
        return event;
    }

    /**
     * 把对象序列化为 JSON 字符串（用于 Kafka sink 与测试断言）。
     *
     * @param value 待序列化对象
     * @return JSON 字符串
     */
    public static String toJson(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("JSON 序列化失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从 JSON 反序列化为指定类型。
     *
     * @param json JSON 字符串
     * @param type 目标类型
     * @param <T>  目标类型泛型
     * @return 反序列化结果
     */
    public static <T> T fromJson(String json, Class<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (Exception e) {
            throw new IllegalArgumentException("JSON 反序列化失败: " + e.getMessage(), e);
        }
    }

    /**
     * 截断日志中的原始报文，避免超长事件污染日志。
     *
     * @param payload 原始报文
     * @return 截断后的报文
     */
    private static String truncate(String payload) {
        if (payload.length() <= MAX_LOG_PAYLOAD) {
            return payload;
        }
        return payload.substring(0, MAX_LOG_PAYLOAD) + "...";
    }
}
