package com.drizzlepal.domains.common.application.service;

import java.util.Map;

import com.drizzlepal.commons.security.PermissionAuditLogger;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import lombok.RequiredArgsConstructor;

/**
 * 默认权限审计日志记录器：委托给 {@link DomainLogger} 记录权限校验事件。
 *
 * <p>
 * 实现了 {@link PermissionAuditLogger} 接口，提供开箱即用的默认实现，
 * 各业务域可直接注入使用，无需重复实现。
 * </p>
 *
 * @see com.drizzlepal.commons.security.aspect.PermissionAspect
 * @see com.drizzlepal.domains.common.domain.port.DomainLogger
 */
@RequiredArgsConstructor
public class DefaultPermissionAuditLogger implements PermissionAuditLogger {

    /**
     * 领域日志记录器，用于记录权限校验审计事件。
     */
    private final DomainLogger domainLogger;

    @Override
    public void logGranted(String userId, String resourceId, String reason) {
        domainLogger.auditEvent(DomainLogger.EVENT_PERMISSION_GRANTED,
                Map.of(DomainLogger.FIELD_USER_ID, userId,
                        DomainLogger.FIELD_RESOURCE_ID, resourceId,
                        DomainLogger.FIELD_RESULT, "granted",
                        DomainLogger.FIELD_REASON, reason));
    }

    @Override
    public void logDenied(String userId, String resourceId, String reason) {
        domainLogger.auditEvent(DomainLogger.EVENT_PERMISSION_DENIED,
                Map.of(DomainLogger.FIELD_USER_ID, userId,
                        DomainLogger.FIELD_RESOURCE_ID, resourceId,
                        DomainLogger.FIELD_RESULT, "denied",
                        DomainLogger.FIELD_REASON, reason));
    }

    @Override
    public void logGranted(String userId, String resourceId, String reason, Map<String, Object> extra) {
        logGranted(userId, resourceId, reason);
    }

    @Override
    public void logDenied(String userId, String resourceId, String reason, Map<String, Object> extra) {
        logDenied(userId, resourceId, reason);
    }

}
