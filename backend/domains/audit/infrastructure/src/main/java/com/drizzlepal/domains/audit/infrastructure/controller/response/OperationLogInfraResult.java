package com.drizzlepal.domains.audit.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 操作日志响应体。
 */
public class OperationLogInfraResult implements InfrastructureResponse {

    /**
     * 主键ID
     */
    private String id;

    /**
     * 链路追踪标识
     */
    private String traceId;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;

    /**
     * 操作用户编码
     */
    private String userId;

    /**
     * 操作用户名
     */
    private String username;

    /**
     * 模块编码
     */
    private String module;

    /**
     * 动作编码
     */
    private String action;

    /**
     * HTTP方法
     */
    private String method;

    /**
     * 请求路径
     */
    private String path;

    /**
     * 目标类型
     */
    private String targetType;

    /**
     * 目标编码
     */
    private String targetId;

    /**
     * 参数脱敏摘要
     */
    private String paramsDigest;

    /**
     * 操作结果
     */
    private String result;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 客户端IP
     */
    private String clientIp;

    /**
     * 用户代理字符串
     */
    private String userAgent;

    /**
     * 设备编码
     */
    private String deviceId;

    /**
     * 耗时（毫秒）
     */
    private Integer costMs;

    /** 无参构造。 */
    public OperationLogInfraResult() {}

    /** 全参构造。 */
    public OperationLogInfraResult(String id, String traceId, LocalDateTime occurredAt, String userId, String username,
            String module, String action, String method, String path, String targetType, String targetId,
            String paramsDigest, String result, String errorCode, String clientIp, String userAgent, String deviceId,
            Integer costMs) {
        this.id = id;
        this.traceId = traceId;
        this.occurredAt = occurredAt;
        this.userId = userId;
        this.username = username;
        this.module = module;
        this.action = action;
        this.method = method;
        this.path = path;
        this.targetType = targetType;
        this.targetId = targetId;
        this.paramsDigest = paramsDigest;
        this.result = result;
        this.errorCode = errorCode;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.deviceId = deviceId;
        this.costMs = costMs;
    }

    /** 获取主键ID。 */
    public String getId() {
        return id;
    }

    /** 获取链路追踪标识。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取事件发生时间。 */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    /** 获取操作用户编码。 */
    public String getUserId() {
        return userId;
    }

    /** 获取操作用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取模块编码。 */
    public String getModule() {
        return module;
    }

    /** 获取动作编码。 */
    public String getAction() {
        return action;
    }

    /** 获取HTTP方法。 */
    public String getMethod() {
        return method;
    }

    /** 获取请求路径。 */
    public String getPath() {
        return path;
    }

    /** 获取目标类型。 */
    public String getTargetType() {
        return targetType;
    }

    /** 获取目标编码。 */
    public String getTargetId() {
        return targetId;
    }

    /** 获取参数脱敏摘要。 */
    public String getParamsDigest() {
        return paramsDigest;
    }

    /** 获取操作结果。 */
    public String getResult() {
        return result;
    }

    /** 获取错误码。 */
    public String getErrorCode() {
        return errorCode;
    }

    /** 获取客户端IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 获取用户代理字符串。 */
    public String getUserAgent() {
        return userAgent;
    }

    /** 获取设备编码。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 获取耗时（毫秒）。 */
    public Integer getCostMs() {
        return costMs;
    }

}
