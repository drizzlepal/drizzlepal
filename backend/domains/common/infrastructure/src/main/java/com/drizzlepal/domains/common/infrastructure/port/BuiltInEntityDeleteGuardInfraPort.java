package com.drizzlepal.domains.common.infrastructure.port;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;

/**
 * 内置实体删除守卫基础设施实现：拦截对内置实体的删除请求，仅在持有 {@code button.admin.builtin.delete} 权限时放行。
 *
 * <p>
 * 方法体为空，实际的权限校验由 {@link com.drizzlepal.commons.security.aspect.PermissionAspect} AOP 切面完成，
 * 若权限不足则抛出 {@link com.drizzlepal.commons.security.PermissionDeniedException}（由全局异常处理器映射为 HTTP 403）。
 * </p>
 */
@Component
public class BuiltInEntityDeleteGuardInfraPort implements BuiltInEntityDeleteGuardAppPort, InfrastructurePort {

    /**
     * 校验内置实体删除权限。
     */
    @Override
    @RequirePermission("button.admin.builtin.delete")
    public void checkAccess() {
        // 权限校验由 {@link com.drizzlepal.commons.security.aspect.PermissionAspect} 完成
    }

}
