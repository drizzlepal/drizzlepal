package com.drizzlepal.domains.audit.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 认证审计事件应用入参：由跨域门面（或本域认证域适配器）构造，经 {@link AuditIngestAppDto} 入队批量落库。
 */
public record LoginAuditAppDto(String traceId, LocalDateTime occurredAt, String eventType, String identifier,
        String userId, String username, String sessionId, String terminal, String deviceId, String clientIp,
        String userAgent, String failReason)  implements ApplicationDto {}
