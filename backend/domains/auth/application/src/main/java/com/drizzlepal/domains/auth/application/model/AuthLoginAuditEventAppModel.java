package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

/**
 * 认证审计事件：一次认证事件（登录成功/失败/锁定/登出/登出全部/刷新拒绝）的应用层快照。
 *
 * <p>
 * 发生时间与 traceId 由审计适配器在投递时补充；查询编码语义见
 * {@code com.drizzlepal.domains.audit.domain.model.LoginAuditEventType}（跨域常量口径一致）。
 * </p>
 */
public record AuthLoginAuditEventAppModel(String eventType, String identifier, String userId, String username,
        String sessionId, String terminal, String deviceId, String clientIp, String userAgent,
        String failReason) implements ApplicationModel {}
