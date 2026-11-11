package com.drizzlepal.domains.audit.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

/**
 * 跨域审计事件命令：auth 域把认证事件（审计成功/失败/锁定/登出/刷新拒绝）推送给审计域落库。
 *
 * <p>
 * 时间统一为 ISO-8601 字符串（含毫秒），避免跨服务序列化 java.time 形态差异。
 * </p>
 */
public class AuditLogRpcApiCommand implements RpcApiCommand {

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
     * 事件类型（LOGIN_SUCCESS/LOGIN_FAIL/LOGIN_LOCKED/LOGOUT/LOGOUT_ALL/REFRESH_REJECT/PERMISSION_GRANTED/RESOURCE_ACCESS_GRANTED/DATA_SCOPE_RESOLVED/USER_SCOPE_CHECKED）
     */
    private final String eventType;

    /**
     * 审计标识（用户名/用户编码，登出类事件可为空）
     */
    private final String identifier;

    /**
     * 资源标识（权限审计事件的资源编码，如菜单/按钮/接口代码；登录类事件可为空）
     */
    private final String resourceId;

    /**
     * 用户编码（审计失败且账号不存在时可为空）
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
     * 终端类型（WEB 等）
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
     * 操作结果（权限审计事件：granted/denied/resolved 等；登录类事件可为空）
     */
    private final String result;

    /**
     * 详情（权限审计事件的失败原因或补充说明；登录失败时为失败原因）
     */
    private final String detail;

    /**
     * 构造认证审计事件命令。
     *
     * @param traceId    链路追踪标识
     * @param occurredAt 事件发生时间（ISO-8601）
     * @param eventType  事件类型（LOGIN_SUCCESS/LOGIN_FAIL/LOGIN_LOCKED/LOGOUT/LOGOUT_ALL/REFRESH_REJECT）
     * @param identifier 审计标识（用户名/用户编码，登出类事件可为空）
     * @param userId     用户编码（审计失败且账号不存在时可为空）
     * @param username   用户名（可为空）
     * @param sessionId  会话标识（登出/刷新类事件携带）
     * @param terminal   终端类型（WEB 等）
     * @param deviceId   设备标识（可为空）
     * @param clientIp   客户端 IP
     * @param userAgent  浏览器 UA
     * @param failReason 失败原因（成功事件为空）
     */
    public AuditLogRpcApiCommand(String traceId, String occurredAt, String eventType, String identifier,
            String resourceId, String userId, String username, String sessionId, String terminal, String deviceId,
            String clientIp, String userAgent, String result, String detail) {
        this.traceId = traceId;
        this.occurredAt = occurredAt;
        this.eventType = eventType;
        this.identifier = identifier;
        this.resourceId = resourceId;
        this.userId = userId;
        this.username = username;
        this.sessionId = sessionId;
        this.terminal = terminal;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.result = result;
        this.detail = detail;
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

    /** 获取审计标识。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 获取资源标识（权限审计事件的资源编码）。 */
    public String getResourceId() {
        return resourceId;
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

    /** 获取终端类型。 */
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

    /** 获取操作结果（granted/denied/resolved 等）。 */
    public String getResult() {
        return result;
    }

    /** 获取详情（失败原因或补充说明）。 */
    public String getDetail() {
        return detail;
    }

}
