package com.drizzlepal.flink.audit.parse;

import com.drizzlepal.flink.audit.model.AuditEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Locale;
import java.util.UUID;

/**
 * 审计事件解析与归一化工具。
 *
 * <p>负责把 Kafka 中的原始 JSON 报文转换为统一的 {@link AuditEvent}：
 * 缺失字段按层次补齐（主题前缀推断类别、级别推断成功标记、自动生成事件 ID 与时间戳），
 * 无法解析的报文直接丢弃并记录告警日志，保证下游算子只看到结构完整的审计事件。</p>
 *
 * <p>所有方法均为纯静态方法（除日志与时间戳默认值外无副作用），便于单元测试。</p>
 */
public final class AuditEventParser {

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(AuditEventParser.class);

    /** JSON 解析器，ObjectMapper 本身线程安全，可复用。 */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 无法识别模块时使用的占位值。 */
    public static final String UNKNOWN = "unknown";

    /** 失败原因中常见的关键字，用于推断失败事件。 */
    private static final String[] FAILURE_KEYWORDS = {"fail", "denied", "invalid", "error", "denied", "拒绝", "失败"};

    /**
     * 工具类禁止实例化。
     */
    private AuditEventParser() {
    }

    /**
     * 解析 JSON 报文（无来源主题提示）。
     *
     * @param json 原始 JSON 报文
     * @return 归一化后的事件；报文为空或不可解析时返回 {@code null}
     */
    public static AuditEvent parse(String json) {
        return parse(json, null);
    }

    /**
     * 解析 JSON 报文并按来源主题推断缺失字段。
     *
     * @param json      原始 JSON 报文
     * @param topicHint 来源 Kafka 主题，可为 {@code null}
     * @return 归一化后的事件；报文为空或不可解析时返回 {@code null}
     */
    public static AuditEvent parse(String json, String topicHint) {
        if (json == null || json.trim().isEmpty()) {
            LOG.warn("丢弃空审计报文，来源主题={}", topicHint);
            return null;
        }
        try {
            JsonNode node = MAPPER.readTree(json);
            if (node == null || !node.isObject()) {
                LOG.warn("丢弃非对象审计报文，来源主题={}，报文={}", topicHint, abbreviate(json));
                return null;
            }
            AuditEvent event = MAPPER.treeToValue(node, AuditEvent.class);
            return normalize(event, topicHint, node.hasNonNull("success"));
        } catch (JsonProcessingException e) {
            LOG.warn("丢弃非法 JSON 审计报文，来源主题={}，原因={}，报文={}",
                    topicHint, e.getOriginalMessage(), abbreviate(json));
            return null;
        }
    }

    /**
     * 归一化事件：补齐缺失的类别、级别、模块、资源 ID、事件 ID、时间戳与扩展属性。
     *
     * @param event         待归一化事件
     * @param topicHint     来源主题，可为 {@code null}
     * @param successParsed 原始报文是否显式给出 {@code success} 字段
     * @return 归一化后的事件；入参为 {@code null} 时返回 {@code null}
     */
    public static AuditEvent normalize(AuditEvent event, String topicHint, boolean successParsed) {
        if (event == null) {
            return null;
        }
        if (event.getAttributes() == null) {
            event.setAttributes(new HashMap<>());
        }
        String category = normalizeCategory(event, topicHint);
        event.setCategory(category);
        if (!successParsed) {
            event.setSuccess(inferSuccess(event));
        }
        if (isBlank(event.getLevel())) {
            event.setLevel(inferLevel(event));
        } else {
            event.setLevel(event.getLevel().trim().toUpperCase(Locale.ROOT));
        }
        if (isBlank(event.getModule())) {
            event.setModule(firstNonBlank(
                    event.getAttributes().get("module"),
                    event.getAttributes().get("service"),
                    category.toLowerCase(Locale.ROOT) + "-" + UNKNOWN));
        }
        if (isBlank(event.getResourceId())) {
            event.setResourceId(firstNonBlank(event.getUserId(), event.getModule(), UNKNOWN));
        }
        if (isBlank(event.getEventId())) {
            event.setEventId(UUID.randomUUID().toString());
        }
        if (event.getTsMs() <= 0L) {
            event.setTsMs(System.currentTimeMillis());
        }
        return event;
    }

    /**
     * 由来源主题推断事件类别。
     *
     * @param topic Kafka 主题名，可为 {@code null}
     * @return 事件类别；无法推断时返回 {@code null}
     */
    public static String categoryFromTopic(String topic) {
        if (isBlank(topic)) {
            return null;
        }
        String lower = topic.toLowerCase(Locale.ROOT);
        if (lower.contains("operation")) {
            return AuditEvent.CATEGORY_OPERATION;
        }
        if (lower.contains("auth")) {
            return AuditEvent.CATEGORY_AUTH;
        }
        if (lower.contains("runtime") || lower.contains("log")) {
            return AuditEvent.CATEGORY_RUNTIME;
        }
        if (lower.contains("risk")) {
            return AuditEvent.CATEGORY_RISK;
        }
        return null;
    }

    /**
     * 推断事件类别：优先使用报文显式类别，其次来源主题，最后按动作与级别启发式判断。
     *
     * @param event     事件
     * @param topicHint 来源主题，可为 {@code null}
     * @return 归一化后的事件类别
     */
    private static String normalizeCategory(AuditEvent event, String topicHint) {
        String explicit = event.getCategory();
        if (!isBlank(explicit)) {
            return explicit.trim().toUpperCase(Locale.ROOT);
        }
        String fromTopic = categoryFromTopic(topicHint);
        if (fromTopic != null) {
            return fromTopic;
        }
        String action = event.getAction() == null ? "" : event.getAction().toUpperCase(Locale.ROOT);
        if (action.contains("LOGIN") || action.contains("SESSION") || action.contains("MFA")
                || action.contains("LOGOUT") || action.contains("TOKEN")) {
            return AuditEvent.CATEGORY_AUTH;
        }
        if (isBlank(event.getUserId()) && !isBlank(event.getMessage())) {
            return AuditEvent.CATEGORY_RUNTIME;
        }
        return AuditEvent.CATEGORY_OPERATION;
    }

    /**
     * 推断事件是否成功：失败原因、动作关键字或级别为错误时判定为失败。
     *
     * @param event 事件
     * @return 成功返回 {@code true}
     */
    private static boolean inferSuccess(AuditEvent event) {
        if (AuditEvent.LEVEL_ERROR.equalsIgnoreCase(event.getLevel())) {
            return false;
        }
        String action = event.getAction() == null ? "" : event.getAction().toUpperCase(Locale.ROOT);
        if (action.contains("FAIL")) {
            return false;
        }
        String reason = event.getReason();
        if (reason != null) {
            String lower = reason.toLowerCase(Locale.ROOT);
            for (String keyword : FAILURE_KEYWORDS) {
                if (lower.contains(keyword)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * 推断日志级别：失败事件为 WARN（运行日志为 ERROR），成功事件为 INFO。
     *
     * @param event 已推断成功标记的事件
     * @return 日志级别
     */
    private static String inferLevel(AuditEvent event) {
        if (event.isSuccess()) {
            return AuditEvent.LEVEL_INFO;
        }
        return AuditEvent.CATEGORY_RUNTIME.equals(event.getCategory())
                ? AuditEvent.LEVEL_ERROR
                : AuditEvent.LEVEL_WARN;
    }

    /**
     * 判断字符串是否为空。
     *
     * @param value 待检查字符串
     * @return 空或空白返回 {@code true}
     */
    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * 返回第一个非空字符串。
     *
     * @param values 候选字符串
     * @return 第一个非空字符串；全部为空时返回 {@code UNKNOWN}
     */
    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (!isBlank(value)) {
                return value;
            }
        }
        return UNKNOWN;
    }

    /**
     * 截断报文用于日志输出，避免日志被超大报文撑爆。
     *
     * @param raw 原始报文
     * @return 截断后的报文
     */
    private static String abbreviate(String raw) {
        return raw.length() <= 256 ? raw : raw.substring(0, 256) + "...";
    }
}
