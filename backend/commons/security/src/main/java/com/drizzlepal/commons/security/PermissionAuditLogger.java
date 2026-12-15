package com.drizzlepal.commons.security;

import java.util.Map;

/**
 * 权限审计日志记录器接口：用于记录权限校验通过/拒绝事件。
 *
 * <p>
 * 由 {@link PermissionAspect} 切面调用，具体实现由各业务域提供（通常委托给 {@code DomainLogger}）。
 * 这样公共安全模块不依赖业务域模块，保持架构分层清晰。
 *
 * @see com.drizzlepal.commons.security.aspect.PermissionAspect
 * @see com.drizzlepal.domains.common.domain.port.DomainLogger
 */
public interface PermissionAuditLogger {

    /**
     * 记录权限校验通过事件。
     *
     * @param userId     用户 ID
     * @param resourceId 资源权限码
     * @param reason     通过原因描述
     */
    void logGranted(String userId, String resourceId, String reason);

    /**
     * 记录权限校验拒绝事件。
     *
     * @param userId     用户 ID
     * @param resourceId 资源权限码
     * @param reason     拒绝原因描述
     */
    void logDenied(String userId, String resourceId, String reason);

    /**
     * 简化记录：构造标准载荷并记录通过事件。
     *
     * @param userId     用户 ID
     * @param resourceId 资源权限码
     * @param reason     通过原因
     */
    default void logGranted(String userId, String resourceId, String reason, Map<String, Object> extra) {
        logGranted(userId, resourceId, reason);
    }

    /**
     * 简化记录：构造标准载荷并记录拒绝事件。
     *
     * @param userId     用户 ID
     * @param resourceId 资源权限码
     * @param reason     拒绝原因
     */
    default void logDenied(String userId, String resourceId, String reason, Map<String, Object> extra) {
        logDenied(userId, resourceId, reason);
    }

}
