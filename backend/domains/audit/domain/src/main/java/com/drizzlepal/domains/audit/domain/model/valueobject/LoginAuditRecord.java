package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;

/**
 * 认证审计记录：一次认证事件（登录成功/失败/锁定/登出/登出全部/刷新令牌拒绝）的事件快照。
 *
 * <p>
 * 事件类型枚举见 {@link LoginAuditEventType}；登录失败但账号不存在时 user_id/username 可为空。
 * </p>
 */
public record LoginAuditRecord(String id, String traceId, LocalDateTime occurredAt, String eventType, String identifier,
        String userId, String username, String sessionId, String terminal, String deviceId, String clientIp,
        String userAgent, String failReason) {}
