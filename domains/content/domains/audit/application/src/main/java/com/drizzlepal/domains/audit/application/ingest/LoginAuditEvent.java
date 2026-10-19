package com.drizzlepal.domains.audit.application.ingest;

import java.time.LocalDateTime;

/**
 * 认证审计事件应用入参：由跨域门面（或本域认证域适配器）构造，经 {@link AuditIngestBuffer} 入队批量落库。
 */
public record LoginAuditEvent(String traceId, LocalDateTime occurredAt, String eventType, String identifier,
        String userId, String username, String sessionId, String terminal, String deviceId, String clientIp,
        String userAgent, String failReason) {}
