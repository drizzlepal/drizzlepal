package com.drizzlepal.domains.audit.application.dto;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.Data;

/**
 * 操作审计事件应用入参：由操作审计切面/兜底拦截器构造，主键缺省时入队阶段补生成。
 */
@Data
public class OperationAuditAppDto implements ApplicationDto {

    /**
     * 链路追踪 ID
     */
    String traceId;

    /**
     * 操作发生时间
     */
    LocalDateTime occurredAt;

    /**
     * 操作用户 ID
     */
    String userId;

    /**
     * 操作用户名
     */
    String username;

    /**
     * 操作所属模块
     */
    String module;

    /**
     * 操作动作（如创建/更新/删除）
     */
    String action;

    /**
     * 请求 HTTP 方法
     */
    String method;

    /**
     * 请求路径
     */
    String path;

    /**
     * 请求参数脱敏摘要
     */
    String paramsDigest;

    /**
     * 操作结果描述
     */
    String result;

    /**
     * 错误码（成功时为空）
     */
    String errorCode;

    /**
     * 客户端 IP 地址
     */
    String clientIp;

    /**
     * 用户代理字符串
     */
    String userAgent;

    /**
     * 设备 ID
     */
    String deviceId;

    /**
     * 操作耗时（毫秒）
     */
    int costMs;

    /**
     * 构造函数
     */
    public OperationAuditAppDto() {}

    /**
     * 构造函数
     * 
     * @param traceId      链路追踪 ID
     * @param occurredAt   操作发生时间
     * @param userId       操作用户 ID
     * @param username     操作用户名
     * @param module       模块
     * @param action       动作
     * @param method       请求 HTTP 方法
     * @param path         请求路径
     * @param paramsDigest 请求参数脱敏摘要
     * @param result       操作结果描述
     * @param errorCode    错误码（成功时为空）
     * @param clientIp     客户端 IP 地址
     * @param userAgent    用户代理字符串
     * @param deviceId     设备 ID
     * @param costMs       操作耗时（毫秒）
     */
    public OperationAuditAppDto(String traceId, LocalDateTime occurredAt, String userId, String username, String module,
            String action, String method, String path, String paramsDigest, String result, String errorCode,
            String clientIp, String userAgent, String deviceId, int costMs) {
        this.traceId = traceId;
        this.occurredAt = occurredAt;
        this.userId = userId;
        this.username = username;
        this.module = module;
        this.action = action;
        this.method = method;
        this.path = path;
        this.paramsDigest = paramsDigest;
        this.result = result;
        this.errorCode = errorCode;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.deviceId = deviceId;
        this.costMs = costMs;
    }
}
