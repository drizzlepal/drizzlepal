package com.drizzlepal.domains.audit.infrastructure.controller.response;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 操作日志响应体。
 */
public  class OperationLogInfraResult implements InfrastructureResponse {

    private String id;

    private String traceId;

    private LocalDateTime occurredAt;

    private String userId;

    private String username;

    private String module;

    private String action;

    private String method;

    private String path;

    private String targetType;

    private String targetId;

    private String paramsDigest;

    private String result;

    private String errorCode;

    private String clientIp;

    private String userAgent;

    private String deviceId;

    private Integer costMs;

    /** 无参构造。 */
    public OperationLogInfraResult () {}

    /** 全参构造。 */
    public OperationLogInfraResult (String id, String traceId, LocalDateTime occurredAt, String userId, String username,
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
