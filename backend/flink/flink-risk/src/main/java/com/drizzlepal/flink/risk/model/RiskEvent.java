package com.drizzlepal.flink.risk.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 统一风控事件模型：把多源 Kafka 事件（风控事件流 / 操作审计 / 登录日志）归一化为同一个载体。
 *
 * <p>该类严格遵循 Flink POJO 规则：public 无参构造、字段私有但具备 public getter/setter、
 * 字段类型具体可序列化。{@code alerts} 与 {@code attributes} 由 CEP 检测器与特征工程写入，
 * 下游 {@code RiskScorer} 据此完成规则打分。
 */
public class RiskEvent implements Serializable {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 登录失败事件类型。 */
    public static final String TYPE_LOGIN_FAIL = "LOGIN_FAIL";

    /** 登录成功事件类型。 */
    public static final String TYPE_LOGIN_SUCCESS = "LOGIN_SUCCESS";

    /** 通用登录事件类型。 */
    public static final String TYPE_LOGIN = "LOGIN";

    /** 注册事件类型。 */
    public static final String TYPE_REGISTER = "REGISTER";

    /** 交易事件类型。 */
    public static final String TYPE_TRANSACTION = "TRANSACTION";

    /** 会话创建事件类型。 */
    public static final String TYPE_SESSION_CREATE = "SESSION_CREATE";

    /** 会话 IP 变更事件类型。 */
    public static final String TYPE_IP_CHANGE = "IP_CHANGE";

    /** 事件唯一标识。 */
    private String eventId;

    /** 事件类型，取值见本类 {@code TYPE_*} 常量。 */
    private String eventType;

    /** 用户标识。 */
    private String userId;

    /** 设备指纹标识。 */
    private String deviceId;

    /** 会话标识。 */
    private String sessionId;

    /** 客户端 IP。 */
    private String ip;

    /** 国家/地区。 */
    private String country;

    /** 城市。 */
    private String city;

    /** 金额（交易类事件使用，非交易事件为 0）。 */
    private double amount;

    /** 资源标识（订单号、文章 ID、接口路径等）。 */
    private String resourceId;

    /** 动作标识（login / pay / create 等）。 */
    private String action;

    /** 事件时间戳（毫秒）。 */
    private long tsMs;

    /** 命中告警列表，由 CEP 检测器追加。 */
    private List<String> alerts = new ArrayList<>();

    /** 附加属性：特征工程写入的窗口统计值以及原始事件的自定义字段。 */
    private Map<String, String> attributes = new LinkedHashMap<>();

    /**
     * Flink POJO 要求的 public 无参构造函数。
     */
    public RiskEvent() {
    }

    /**
     * 获取事件唯一标识。
     * @return eventId
     */
    public String getEventId() {
        return eventId;
    }

    /**
     * 设置事件唯一标识。
     * @param eventId 事件唯一标识
     */
    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    /**
     * 获取事件类型。
     * @return eventType
     */
    public String getEventType() {
        return eventType;
    }

    /**
     * 设置事件类型。
     * @param eventType 事件类型
     */
    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    /**
     * 获取用户标识。
     * @return userId
     */
    public String getUserId() {
        return userId;
    }

    /**
     * 设置用户标识。
     * @param userId 用户标识
     */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /**
     * 获取设备指纹标识。
     * @return deviceId
     */
    public String getDeviceId() {
        return deviceId;
    }

    /**
     * 设置设备指纹标识。
     * @param deviceId 设备指纹标识
     */
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    /**
     * 获取会话标识。
     * @return sessionId
     */
    public String getSessionId() {
        return sessionId;
    }

    /**
     * 设置会话标识。
     * @param sessionId 会话标识
     */
    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    /**
     * 获取客户端 IP。
     * @return ip
     */
    public String getIp() {
        return ip;
    }

    /**
     * 设置客户端 IP。
     * @param ip 客户端 IP
     */
    public void setIp(String ip) {
        this.ip = ip;
    }

    /**
     * 获取国家/地区。
     * @return country
     */
    public String getCountry() {
        return country;
    }

    /**
     * 设置国家/地区。
     * @param country 国家/地区
     */
    public void setCountry(String country) {
        this.country = country;
    }

    /**
     * 获取城市。
     * @return city
     */
    public String getCity() {
        return city;
    }

    /**
     * 设置城市。
     * @param city 城市
     */
    public void setCity(String city) {
        this.city = city;
    }

    /**
     * 获取金额（交易类事件使用，非交易事件为 0）。
     * @return amount
     */
    public double getAmount() {
        return amount;
    }

    /**
     * 设置金额（交易类事件使用，非交易事件为 0）。
     * @param amount 金额
     */
    public void setAmount(double amount) {
        this.amount = amount;
    }

    /**
     * 获取资源标识（订单号、文章 ID、接口路径等）。
     * @return resourceId
     */
    public String getResourceId() {
        return resourceId;
    }

    /**
     * 设置资源标识（订单号、文章 ID、接口路径等）。
     * @param resourceId 资源标识
     */
    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    /**
     * 获取动作标识（login / pay / create 等）。
     * @return action
     */
    public String getAction() {
        return action;
    }

    /**
     * 设置动作标识（login / pay / create 等）。
     * @param action 动作标识
     */
    public void setAction(String action) {
        this.action = action;
    }

    /**
     * 获取事件时间戳（毫秒）。
     * @return tsMs
     */
    public long getTsMs() {
        return tsMs;
    }

    /**
     * 设置事件时间戳（毫秒）。
     * @param tsMs 事件时间戳（毫秒）
     */
    public void setTsMs(long tsMs) {
        this.tsMs = tsMs;
    }

    /**
     * 获取命中告警列表，由 CEP 检测器追加。
     * @return alerts
     */
    public List<String> getAlerts() {
        return alerts;
    }

    /**
     * 设置告警列表，传入 {@code null} 时重置为空列表，避免下游空指针。
     *
     * @param alerts 告警列表
     */
    public void setAlerts(List<String> alerts) {
        this.alerts = alerts == null ? new ArrayList<>() : alerts;
    }

    /**
     * 获取附加属性：特征工程写入的窗口统计值以及原始事件的自定义字段。
     * @return attributes
     */
    public Map<String, String> getAttributes() {
        return attributes;
    }

    /**
     * 设置附加属性，传入 {@code null} 时重置为空映射，避免下游空指针。
     *
     * @param attributes 附加属性映射
     */
    public void setAttributes(Map<String, String> attributes) {
        this.attributes = attributes == null ? new LinkedHashMap<>() : attributes;
    }

    /**
     * 追加一条告警类型（幂等：重复追加不会产生重复项）。
     *
     * @param alert 告警类型，例如 {@code BRUTE_FORCE}
     */
    public void addAlert(String alert) {
        if (alert == null || alert.isBlank()) {
            return;
        }
        if (!alerts.contains(alert)) {
            alerts.add(alert);
        }
    }

    /**
     * 判断事件是否命中了指定告警。
     *
     * @param alert 告警类型
     * @return 命中返回 {@code true}
     */
    public boolean hasAlert(String alert) {
        return alerts.contains(alert);
    }

    /**
     * 判断事件是否为登录类事件（成功或失败）。
     *
     * @return 登录类事件返回 {@code true}
     */
    public boolean isLogin() {
        return TYPE_LOGIN.equals(eventType)
                || TYPE_LOGIN_SUCCESS.equals(eventType)
                || TYPE_LOGIN_FAIL.equals(eventType);
    }

    /**
     * 深拷贝事件：集合字段重新分配，避免 CEP 分支之间相互污染。
     *
     * @return 与当前事件内容一致的新实例
     */
    public RiskEvent copy() {
        RiskEvent copy = new RiskEvent();
        copy.eventId = this.eventId;
        copy.eventType = this.eventType;
        copy.userId = this.userId;
        copy.deviceId = this.deviceId;
        copy.sessionId = this.sessionId;
        copy.ip = this.ip;
        copy.country = this.country;
        copy.city = this.city;
        copy.amount = this.amount;
        copy.resourceId = this.resourceId;
        copy.action = this.action;
        copy.tsMs = this.tsMs;
        copy.alerts = new ArrayList<>(this.alerts);
        copy.attributes = new LinkedHashMap<>(this.attributes);
        return copy;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RiskEvent)) {
            return false;
        }
        RiskEvent that = (RiskEvent) other;
        return Double.compare(that.amount, amount) == 0
                && tsMs == that.tsMs
                && Objects.equals(eventId, that.eventId)
                && Objects.equals(eventType, that.eventType)
                && Objects.equals(userId, that.userId)
                && Objects.equals(deviceId, that.deviceId)
                && Objects.equals(sessionId, that.sessionId)
                && Objects.equals(ip, that.ip)
                && Objects.equals(country, that.country)
                && Objects.equals(city, that.city)
                && Objects.equals(resourceId, that.resourceId)
                && Objects.equals(action, that.action)
                && Objects.equals(alerts, that.alerts)
                && Objects.equals(attributes, that.attributes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, eventType, userId, deviceId, sessionId, ip, country, city,
                amount, resourceId, action, tsMs, alerts, attributes);
    }

    @Override
    public String toString() {
        return "RiskEvent{eventId='" + eventId + "', eventType='" + eventType + "', userId='" + userId
                + "', deviceId='" + deviceId + "', sessionId='" + sessionId + "', ip='" + ip
                + "', amount=" + amount + ", tsMs=" + tsMs + ", alerts=" + alerts
                + ", attributes=" + attributes + '}';
    }
}
