package com.drizzlepal.domains.audit.application.dto;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 认证审计事件应用入参：由跨域门面（或本域认证域适配器）构造，经 {@link AuditIngestAppDto} 入队批量落库。
 */
@AllArgsConstructor
@Data
public class LoginAuditAppDto implements ApplicationDto {

    /**
     * 链路追踪 ID
     */
    String traceId;

    /**
     * 认证事件发生时间
     */
    LocalDateTime occurredAt;

    /**
     * 认证事件类型（登录/登出/刷新令牌等）
     */
    String eventType;

    /**
     * 认证标识（如登录账号/手机号）
     */
    String identifier;

    /**
     * 用户 ID
     */
    String userId;

    /**
     * 用户名
     */
    String username;

    /**
     * 会话 ID
     */
    String sessionId;

    /**
     * 客户端终端类型
     */
    String terminal;

    /**
     * 设备 ID
     */
    String deviceId;

    /**
     * 客户端 IP 地址
     */
    String clientIp;

    /**
     * 用户代理字符串
     */
    String userAgent;

    /**
     * 认证失败原因（成功时为空）
     */
    String failReason;

}
