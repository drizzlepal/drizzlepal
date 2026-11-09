package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 操作审计记录：一次管理端写操作（或显式 {@code @TraceLog} 方法调用）的事件快照。
 *
 * <p>
 * 不可变事件，只追加不修改；失败事件缺失 error_code 表示被拒绝时的原始异常类型未知。
 * </p>
 */
public class OperationAuditRecordDomainValueObj implements DomainValueObject {

    /** 操作审计记录 ID。 */
    private final String id;

    /** 链路 ID。 */
    private final String traceId;

    /** 操作发生时间。 */
    private final LocalDateTime occurredAt;

    /** 操作用户 ID。 */
    private final String userId;

    /** 操作用户名。 */
    private final String username;

    /** 操作所属模块。 */
    private final String module;

    /** 操作动作。 */
    private final String action;

    /** 请求 HTTP 方法。 */
    private final String method;

    /** 请求路径。 */
    private final String path;

    /** 目标资源类型。 */
    private final String targetType;

    /** 目标资源 ID。 */
    private final String targetId;

    /** 请求参数脱敏摘要。 */
    private final String paramsDigest;

    /** 操作结果。 */
    private final String result;

    /** 错误码，失败时填充。 */
    private final String errorCode;

    /** 客户端 IP。 */
    private final String clientIp;

    /** 用户代理字符串。 */
    private final String userAgent;

    /** 设备 ID。 */
    private final String deviceId;

    /** 耗时（毫秒）。 */
    private final int costMs;

    /**
     * 构造操作审计记录值对象。
     *
     * @param id          操作审计记录 ID
     * @param traceId     链路 ID
     * @param occurredAt  操作发生时间
     * @param userId      操作用户 ID
     * @param username    操作用户名
     * @param module      操作所属模块
     * @param action      操作动作
     * @param method      请求 HTTP 方法
     * @param path        请求路径
     * @param targetType  目标资源类型
     * @param targetId    目标资源 ID
     * @param paramsDigest 请求参数脱敏摘要
     * @param result      操作结果
     * @param errorCode   错误码，失败时填充
     * @param clientIp    客户端 IP
     * @param userAgent   用户代理字符串
     * @param deviceId    设备 ID
     * @param costMs      耗时（毫秒）
     */
    public OperationAuditRecordDomainValueObj(String id, String traceId, LocalDateTime occurredAt, String userId,
            String username, String module, String action, String method, String path, String targetType, String targetId,
            String paramsDigest, String result, String errorCode, String clientIp, String userAgent, String deviceId,
            int costMs) {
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

    /** 获取操作审计记录 ID。 */
    public String getId() {
        return id;
    }

    /** 获取链路 ID。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取操作发生时间。 */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    /** 获取操作用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 获取操作用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取操作所属模块。 */
    public String getModule() {
        return module;
    }

    /** 获取操作动作。 */
    public String getAction() {
        return action;
    }

    /** 获取请求 HTTP 方法。 */
    public String getMethod() {
        return method;
    }

    /** 获取请求路径。 */
    public String getPath() {
        return path;
    }

    /** 获取目标资源类型。 */
    public String getTargetType() {
        return targetType;
    }

    /** 获取目标资源 ID。 */
    public String getTargetId() {
        return targetId;
    }

    /** 获取请求参数脱敏摘要。 */
    public String getParamsDigest() {
        return paramsDigest;
    }

    /** 获取操作结果。 */
    public String getResult() {
        return result;
    }

    /** 获取错误码，失败时填充。 */
    public String getErrorCode() {
        return errorCode;
    }

    /** 获取客户端 IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 获取用户代理字符串。 */
    public String getUserAgent() {
        return userAgent;
    }

    /** 获取设备 ID。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 获取耗时（毫秒）。 */
    public int getCostMs() {
        return costMs;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        OperationAuditRecordDomainValueObj that = (OperationAuditRecordDomainValueObj) o;
        return costMs == that.costMs && id.equals(that.id) && traceId.equals(that.traceId)
                && occurredAt.equals(that.occurredAt) && userId.equals(that.userId)
                && username.equals(that.username) && module.equals(that.module) && action.equals(that.action)
                && method.equals(that.method) && path.equals(that.path) && targetType.equals(that.targetType)
                && targetId.equals(that.targetId) && paramsDigest.equals(that.paramsDigest)
                && result.equals(that.result) && errorCode.equals(that.errorCode) && clientIp.equals(that.clientIp)
                && userAgent.equals(that.userAgent) && deviceId.equals(that.deviceId);
    }

    @Override
    public int hashCode() {
        int result = id.hashCode();
        result = 31 * result + traceId.hashCode();
        result = 31 * result + occurredAt.hashCode();
        result = 31 * result + userId.hashCode();
        result = 31 * result + username.hashCode();
        result = 31 * result + module.hashCode();
        result = 31 * result + action.hashCode();
        result = 31 * result + method.hashCode();
        result = 31 * result + path.hashCode();
        result = 31 * result + targetType.hashCode();
        result = 31 * result + targetId.hashCode();
        result = 31 * result + paramsDigest.hashCode();
        result = 31 * result + Integer.hashCode(result);
        result = 31 * result + errorCode.hashCode();
        result = 31 * result + clientIp.hashCode();
        result = 31 * result + userAgent.hashCode();
        result = 31 * result + deviceId.hashCode();
        result = 31 * result + Integer.hashCode(costMs);
        return result;
    }

    @Override
    public String toString() {
        return "OperationAuditRecordDomainValueObj{id='" + id + "', traceId='" + traceId + "', occurredAt="
                + occurredAt + ", userId='" + userId + "', username='" + username + "', module='" + module
                + "', action='" + action + "', method='" + method + "', path='" + path + "', targetType='"
                + targetType + "', targetId='" + targetId + "', paramsDigest='" + paramsDigest + "', result='"
                + result + "', errorCode='" + errorCode + "', clientIp='" + clientIp + "', userAgent='" + userAgent
                + "', deviceId='" + deviceId + "', costMs=" + costMs + "}";
    }

}
