package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 认证审计记录：一次认证事件（登录成功/失败/锁定/登出/登出全部/刷新令牌拒绝）的事件快照。
 *
 * <p>
 * 事件类型枚举见 {@link LoginAuditEventTypeDomainValueObj}；登录失败但账号不存在时
 * user_id/username 可为空。
 * </p>
 */
public class LoginAuditRecordDomainValueObj implements DomainValueObject {

    /** 认证审计记录 ID。 */
    private final String id;

    /** 链路 ID。 */
    private final String traceId;

    /** 认证事件发生时间。 */
    private final LocalDateTime occurredAt;

    /** 认证事件类型。 */
    private final String eventType;

    /** 认证标识（账号/手机号等）。 */
    private final String identifier;

    /** 用户 ID，未注册账号时可为空。 */
    private final String userId;

    /** 用户名，未注册账号时可为空。 */
    private final String username;

    /** 会话 ID。 */
    private final String sessionId;

    /** 终端类型。 */
    private final String terminal;

    /** 设备 ID。 */
    private final String deviceId;

    /** 客户端 IP。 */
    private final String clientIp;

    /** 用户代理字符串。 */
    private final String userAgent;

    /** 失败原因，成功时为空。 */
    private final String failReason;

    /**
     * 构造认证审计记录值对象。
     *
     * @param id        认证审计记录 ID
     * @param traceId   链路 ID
     * @param occurredAt 认证事件发生时间
     * @param eventType 认证事件类型
     * @param identifier 认证标识（账号/手机号等）
     * @param userId    用户 ID，未注册账号时可为空
     * @param username  用户名，未注册账号时可为空
     * @param sessionId 会话 ID
     * @param terminal  终端类型
     * @param deviceId  设备 ID
     * @param clientIp  客户端 IP
     * @param userAgent 用户代理字符串
     * @param failReason 失败原因，成功时为空
     */
    public LoginAuditRecordDomainValueObj(String id, String traceId, LocalDateTime occurredAt, String eventType,
            String identifier, String userId, String username, String sessionId, String terminal, String deviceId,
            String clientIp, String userAgent, String failReason) {
        this.id = id;
        this.traceId = traceId;
        this.occurredAt = occurredAt;
        this.eventType = eventType;
        this.identifier = identifier;
        this.userId = userId;
        this.username = username;
        this.sessionId = sessionId;
        this.terminal = terminal;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.failReason = failReason;
    }

    public String getId() {
        return id;
    }

    public String getTraceId() {
        return traceId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public String getEventType() {
        return eventType;
    }

    public String getIdentifier() {
        return identifier;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTerminal() {
        return terminal;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getClientIp() {
        return clientIp;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getFailReason() {
        return failReason;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        LoginAuditRecordDomainValueObj that = (LoginAuditRecordDomainValueObj) o;
        return id.equals(that.id) && traceId.equals(that.traceId) && occurredAt.equals(that.occurredAt)
                && eventType.equals(that.eventType) && identifier.equals(that.identifier)
                && userId.equals(that.userId) && username.equals(that.username) && sessionId.equals(that.sessionId)
                && terminal.equals(that.terminal) && deviceId.equals(that.deviceId) && clientIp.equals(that.clientIp)
                && userAgent.equals(that.userAgent) && failReason.equals(that.failReason);
    }

    @Override
    public int hashCode() {
        int result = id.hashCode();
        result = 31 * result + traceId.hashCode();
        result = 31 * result + occurredAt.hashCode();
        result = 31 * result + eventType.hashCode();
        result = 31 * result + identifier.hashCode();
        result = 31 * result + userId.hashCode();
        result = 31 * result + username.hashCode();
        result = 31 * result + sessionId.hashCode();
        result = 31 * result + terminal.hashCode();
        result = 31 * result + deviceId.hashCode();
        result = 31 * result + clientIp.hashCode();
        result = 31 * result + userAgent.hashCode();
        result = 31 * result + failReason.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "LoginAuditRecordDomainValueObj{id='" + id + "', traceId='" + traceId + "', occurredAt="
                + occurredAt + ", eventType='" + eventType + "', identifier='" + identifier + "', userId='" + userId
                + "', username='" + username + "', sessionId='" + sessionId + "', terminal='" + terminal
                + "', deviceId='" + deviceId + "', clientIp='" + clientIp + "', userAgent='" + userAgent
                + "', failReason='" + failReason + "'}";
    }

}
