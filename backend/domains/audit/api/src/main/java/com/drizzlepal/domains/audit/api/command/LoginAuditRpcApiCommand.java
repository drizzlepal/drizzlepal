package com.drizzlepal.domains.audit.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

/**
 * 跨域登录审计事件命令：auth 域把认证事件（登录成功/失败/锁定/登出/刷新拒绝）推送给审计域落库。
 *
 * <p>
 * 时间统一为 ISO-8601 字符串（含毫秒），避免跨服务序列化 java.time 形态差异。
 * </p>
 */
public class LoginAuditRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 链路追踪标识
     */
    private final String traceId;

    /**
     * 事件发生时间（ISO-8601）
     */
    private final String occurredAt;

    /**
     * 事件类型（LOGIN_SUCCESS/LOGIN_FAIL/LOGIN_LOCKED/LOGOUT/LOGOUT_ALL/REFRESH_REJECT）
     */
    private final String eventType;

    /**
     * 登录标识（用户名/用户编码，登出类事件可为空）
     */
    private final String identifier;

    /**
     * 用户编码（登录失败且账号不存在时可为空）
     */
    private final String userId;

    /**
     * 用户名（可为空）
     */
    private final String username;

    /**
     * 会话标识（登出/刷新类事件携带）
     */
    private final String sessionId;

    /**
     * 登录终端（WEB 等）
     */
    private final String terminal;

    /**
     * 设备标识（可为空）
     */
    private final String deviceId;

    /**
     * 客户端 IP
     */
    private final String clientIp;

    /**
     * 浏览器 UA
     */
    private final String userAgent;

    /**
     * 失败原因（成功事件为空）
     */
    private final String failReason;

    /**
     * 构造认证审计事件命令。
     *
     * @param traceId
     *        链路追踪标识
     * @param occurredAt
     *        事件发生时间（ISO-8601）
     * @param eventType
     *        事件类型（LOGIN_SUCCESS/LOGIN_FAIL/LOGIN_LOCKED/LOGOUT/LOGOUT_ALL/REFRESH_REJECT）
     * @param identifier
     *        登录标识（用户名/用户编码，登出类事件可为空）
     * @param userId
     *        用户编码（登录失败且账号不存在时可为空）
     * @param username
     *        用户名（可为空）
     * @param sessionId
     *        会话标识（登出/刷新类事件携带）
     * @param terminal
     *        登录终端（WEB 等）
     * @param deviceId
     *        设备标识（可为空）
     * @param clientIp
     *        客户端 IP
     * @param userAgent
     *        浏览器 UA
     * @param failReason
     *        失败原因（成功事件为空）
     */
    public LoginAuditRpcApiCommand(String traceId, String occurredAt, String eventType, String identifier,
            String userId, String username, String sessionId, String terminal, String deviceId, String clientIp,
            String userAgent, String failReason) {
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

    /** 获取链路追踪标识。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取事件发生时间（ISO-8601）。 */
    public String getOccurredAt() {
        return occurredAt;
    }

    /** 获取事件类型。 */
    public String getEventType() {
        return eventType;
    }

    /** 获取登录标识。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 获取用户编码。 */
    public String getUserId() {
        return userId;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取会话标识。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 获取登录终端。 */
    public String getTerminal() {
        return terminal;
    }

    /** 获取设备标识。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 获取客户端 IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 获取浏览器 UA。 */
    public String getUserAgent() {
        return userAgent;
    }

    /** 获取失败原因。 */
    public String getFailReason() {
        return failReason;
    }

}
