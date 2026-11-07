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

    public String getId() {
        return id;
    }

    public String getTraceId() {
        return traceId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getModule() {
        return module;
    }

    public String getAction() {
        return action;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    public String getTargetType() {
        return targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public String getParamsDigest() {
        return paramsDigest;
    }

    public String getResult() {
        return result;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getClientIp() {
        return clientIp;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public Integer getCostMs() {
        return costMs;
    }

}
