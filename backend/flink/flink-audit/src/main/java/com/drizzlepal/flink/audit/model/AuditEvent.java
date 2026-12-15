package com.drizzlepal.flink.audit.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 统一审计事件模型。
 *
 * <p>操作审计、认证审计、运行日志、风控事件四类 Kafka 源数据经解析归一化后统一为本模型，
 * 供窗口聚合（{@code AuditFeatureEngineering}）与 CEP 异常检测（{@code AnomalyDetector}）消费。</p>
 *
 * <p>本类为 Flink POJO：提供无参构造、私有字段 + 公有 getter/setter，可直接进行类型推断与状态序列化。</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuditEvent implements Serializable {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 事件类别：操作审计。 */
    public static final String CATEGORY_OPERATION = "OPERATION";

    /** 事件类别：认证审计。 */
    public static final String CATEGORY_AUTH = "AUTH";

    /** 事件类别：运行日志。 */
    public static final String CATEGORY_RUNTIME = "RUNTIME";

    /** 事件类别：风控事件。 */
    public static final String CATEGORY_RISK = "RISK";

    /** 日志级别：信息。 */
    public static final String LEVEL_INFO = "INFO";

    /** 日志级别：告警。 */
    public static final String LEVEL_WARN = "WARN";

    /** 日志级别：错误。 */
    public static final String LEVEL_ERROR = "ERROR";

    /** 事件唯一标识。 */
    private String eventId;

    /** 事件类别，取值见 {@code CATEGORY_*} 常量。 */
    private String category;

    /** 业务模块（如 auth、tag、content）。 */
    private String module;

    /** 具体动作（如 LOGIN、CREATE_ARTICLE、DELETE）。 */
    private String action;

    /** 操作用户 ID。 */
    private String userId;

    /** 租户 ID，用于多租户隔离。 */
    private String tenantId;

    /** 客户端 IP。 */
    private String ip;

    /** 资源 ID（被操作的实体主键）。 */
    private String resourceId;

    /** 日志级别，取值见 {@code LEVEL_*} 常量。 */
    private String level;

    /** 是否成功。 */
    private boolean success = true;

    /** 处理耗时（毫秒），未知时为 0。 */
    private long latencyMs;

    /** 失败原因或告警原因。 */
    private String reason;

    /** 原始日志正文（运行日志场景使用）。 */
    private String message;

    /** 事件时间戳（毫秒），未知时为 0，由解析器补齐。 */
    private long tsMs;

    /** 扩展属性，承载未建模的维度信息。 */
    private Map<String, String> attributes = new HashMap<>();

    /**
     * 构造空事件，供反序列化与 Flink POJO 类型推断使用。
     */
    public AuditEvent() {
    }

    /**
     * 读取事件唯一标识。
     *
     * @return 事件唯一标识
     */
    public String getEventId() {
        return eventId;
    }

    /**
     * 设置事件唯一标识。
     *
     * @param eventId 事件唯一标识
     */
    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    /**
     * 读取事件类别。
     *
     * @return 事件类别
     */
    public String getCategory() {
        return category;
    }

    /**
     * 设置事件类别。
     *
     * @param category 事件类别
     */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * 读取业务模块。
     *
     * @return 业务模块
     */
    public String getModule() {
        return module;
    }

    /**
     * 设置业务模块。
     *
     * @param module 业务模块
     */
    public void setModule(String module) {
        this.module = module;
    }

    /**
     * 读取具体动作。
     *
     * @return 具体动作
     */
    public String getAction() {
        return action;
    }

    /**
     * 设置具体动作。
     *
     * @param action 具体动作
     */
    public void setAction(String action) {
        this.action = action;
    }

    /**
     * 读取操作用户 ID。
     *
     * @return 操作用户 ID
     */
    public String getUserId() {
        return userId;
    }

    /**
     * 设置操作用户 ID。
     *
     * @param userId 操作用户 ID
     */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /**
     * 读取租户 ID。
     *
     * @return 租户 ID
     */
    public String getTenantId() {
        return tenantId;
    }

    /**
     * 设置租户 ID。
     *
     * @param tenantId 租户 ID
     */
    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    /**
     * 读取客户端 IP。
     *
     * @return 客户端 IP
     */
    public String getIp() {
        return ip;
    }

    /**
     * 设置客户端 IP。
     *
     * @param ip 客户端 IP
     */
    public void setIp(String ip) {
        this.ip = ip;
    }

    /**
     * 读取资源 ID。
     *
     * @return 资源 ID
     */
    public String getResourceId() {
        return resourceId;
    }

    /**
     * 设置资源 ID。
     *
     * @param resourceId 资源 ID
     */
    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    /**
     * 读取日志级别。
     *
     * @return 日志级别
     */
    public String getLevel() {
        return level;
    }

    /**
     * 设置日志级别。
     *
     * @param level 日志级别
     */
    public void setLevel(String level) {
        this.level = level;
    }

    /**
     * 判断事件是否成功。
     *
     * @return 成功返回 {@code true}
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * 设置事件是否成功。
     *
     * @param success 是否成功
     */
    public void setSuccess(boolean success) {
        this.success = success;
    }

    /**
     * 读取处理耗时。
     *
     * @return 处理耗时（毫秒）
     */
    public long getLatencyMs() {
        return latencyMs;
    }

    /**
     * 设置处理耗时。
     *
     * @param latencyMs 处理耗时（毫秒）
     */
    public void setLatencyMs(long latencyMs) {
        this.latencyMs = latencyMs;
    }

    /**
     * 读取失败原因。
     *
     * @return 失败原因
     */
    public String getReason() {
        return reason;
    }

    /**
     * 设置失败原因。
     *
     * @param reason 失败原因
     */
    public void setReason(String reason) {
        this.reason = reason;
    }

    /**
     * 读取原始日志正文。
     *
     * @return 原始日志正文
     */
    public String getMessage() {
        return message;
    }

    /**
     * 设置原始日志正文。
     *
     * @param message 原始日志正文
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * 读取事件时间戳。
     *
     * @return 事件时间戳（毫秒）
     */
    public long getTsMs() {
        return tsMs;
    }

    /**
     * 设置事件时间戳。
     *
     * @param tsMs 事件时间戳（毫秒）
     */
    public void setTsMs(long tsMs) {
        this.tsMs = tsMs;
    }

    /**
     * 读取扩展属性。
     *
     * @return 扩展属性
     */
    public Map<String, String> getAttributes() {
        return attributes;
    }

    /**
     * 设置扩展属性。
     *
     * @param attributes 扩展属性
     */
    public void setAttributes(Map<String, String> attributes) {
        this.attributes = attributes;
    }

    /**
     * 判断事件是否为错误级别。
     *
     * @return 错误级别返回 {@code true}
     */
    public boolean isErrorLevel() {
        return LEVEL_ERROR.equalsIgnoreCase(level);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AuditEvent)) {
            return false;
        }
        AuditEvent that = (AuditEvent) other;
        return success == that.success
                && latencyMs == that.latencyMs
                && tsMs == that.tsMs
                && Objects.equals(eventId, that.eventId)
                && Objects.equals(category, that.category)
                && Objects.equals(module, that.module)
                && Objects.equals(action, that.action)
                && Objects.equals(userId, that.userId)
                && Objects.equals(tenantId, that.tenantId)
                && Objects.equals(ip, that.ip)
                && Objects.equals(resourceId, that.resourceId)
                && Objects.equals(level, that.level)
                && Objects.equals(reason, that.reason)
                && Objects.equals(message, that.message)
                && Objects.equals(attributes, that.attributes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, category, module, action, userId, tenantId, ip, resourceId,
                level, success, latencyMs, reason, message, tsMs, attributes);
    }

    @Override
    public String toString() {
        return "AuditEvent{eventId='" + eventId + "', category='" + category + "', module='" + module
                + "', action='" + action + "', userId='" + userId + "', level='" + level
                + "', success=" + success + ", latencyMs=" + latencyMs + ", tsMs=" + tsMs + '}';
    }
}
