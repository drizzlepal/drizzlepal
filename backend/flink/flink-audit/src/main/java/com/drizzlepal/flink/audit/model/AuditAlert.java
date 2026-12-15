package com.drizzlepal.flink.audit.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;
import java.util.Objects;

/**
 * 审计告警模型。
 *
 * <p>由 {@code AnomalyDetector} 的 CEP 模式命中后生成，经 {@code AlertsSink} 按
 * （告警类型 + 资源 ID）滑动窗口去重后下发到 Kafka 等告警通道。</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuditAlert implements Serializable {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 告警唯一标识。 */
    private String alertId;

    /** 告警类型（如 ERROR_SPIKE、LOGIN_FAIL_SPIKE）。 */
    private String alertType;

    /** 告警级别（HIGH / MEDIUM / LOW）。 */
    private String severity;

    /** 资源标识（模块、用户或 IP）。 */
    private String resourceId;

    /** 业务模块。 */
    private String module;

    /** 告警描述。 */
    private String message;

    /** 命中模式的事件数量。 */
    private int count;

    /** 检测窗口（如 1min、5min）。 */
    private String window;

    /** 告警时间戳（毫秒）。 */
    private long tsMs;

    /**
     * 构造空告警对象，供反序列化与 Flink POJO 类型推断使用。
     */
    public AuditAlert() {
    }

    /**
     * 读取告警唯一标识。
     *
     * @return 告警唯一标识
     */
    public String getAlertId() {
        return alertId;
    }

    /**
     * 设置告警唯一标识。
     *
     * @param alertId 告警唯一标识
     */
    public void setAlertId(String alertId) {
        this.alertId = alertId;
    }

    /**
     * 读取告警类型。
     *
     * @return 告警类型
     */
    public String getAlertType() {
        return alertType;
    }

    /**
     * 设置告警类型。
     *
     * @param alertType 告警类型
     */
    public void setAlertType(String alertType) {
        this.alertType = alertType;
    }

    /**
     * 读取告警级别。
     *
     * @return 告警级别
     */
    public String getSeverity() {
        return severity;
    }

    /**
     * 设置告警级别。
     *
     * @param severity 告警级别
     */
    public void setSeverity(String severity) {
        this.severity = severity;
    }

    /**
     * 读取资源标识。
     *
     * @return 资源标识
     */
    public String getResourceId() {
        return resourceId;
    }

    /**
     * 设置资源标识。
     *
     * @param resourceId 资源标识
     */
    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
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
     * 读取告警描述。
     *
     * @return 告警描述
     */
    public String getMessage() {
        return message;
    }

    /**
     * 设置告警描述。
     *
     * @param message 告警描述
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * 读取命中事件数量。
     *
     * @return 命中事件数量
     */
    public int getCount() {
        return count;
    }

    /**
     * 设置命中事件数量。
     *
     * @param count 命中事件数量
     */
    public void setCount(int count) {
        this.count = count;
    }

    /**
     * 读取检测窗口。
     *
     * @return 检测窗口
     */
    public String getWindow() {
        return window;
    }

    /**
     * 设置检测窗口。
     *
     * @param window 检测窗口
     */
    public void setWindow(String window) {
        this.window = window;
    }

    /**
     * 读取告警时间戳。
     *
     * @return 告警时间戳（毫秒）
     */
    public long getTsMs() {
        return tsMs;
    }

    /**
     * 设置告警时间戳。
     *
     * @param tsMs 告警时间戳（毫秒）
     */
    public void setTsMs(long tsMs) {
        this.tsMs = tsMs;
    }

    /**
     * 生成去重键：告警类型 + 资源 ID。
     *
     * @return 去重键
     */
    public String dedupKey() {
        return (alertType == null ? "" : alertType) + "|" + (resourceId == null ? "" : resourceId);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AuditAlert)) {
            return false;
        }
        AuditAlert that = (AuditAlert) other;
        return count == that.count
                && tsMs == that.tsMs
                && Objects.equals(alertId, that.alertId)
                && Objects.equals(alertType, that.alertType)
                && Objects.equals(severity, that.severity)
                && Objects.equals(resourceId, that.resourceId)
                && Objects.equals(module, that.module)
                && Objects.equals(message, that.message)
                && Objects.equals(window, that.window);
    }

    @Override
    public int hashCode() {
        return Objects.hash(alertId, alertType, severity, resourceId, module, message, count, window, tsMs);
    }

    @Override
    public String toString() {
        return "AuditAlert{alertId='" + alertId + "', alertType='" + alertType + "', severity='" + severity
                + "', resourceId='" + resourceId + "', module='" + module + "', count=" + count
                + ", window='" + window + "', tsMs=" + tsMs + '}';
    }
}
