package com.drizzlepal.domains.content.infrastructure.port;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;
import com.drizzlepal.domains.content.application.port.AnonymousReadGuardAppPort;
import com.drizzlepal.domains.content.application.port.ContentAuthorizationAppPort;
import com.drizzlepal.domains.content.domain.model.valueobject.AuthConstantsDomainValueObj;

/**
 * 匿名公开只读守卫实现：以匿名访客为固定校验主体，校验其是否仍持有公开只读资源权限。
 *
 * <p>
 * 匿名请求没有访问令牌，切面无法从令牌解析用户；这里通过 {@link RequirePermission#subject()} 固定主体，
 * 保证权限判定只发生在匿名分支内，同时保留 auth 域 RBAC 对匿名角色的实时控制能力。
 * </p>
 */
@Component
public class AnonymousReadGuardInfraPort implements AnonymousReadGuardAppPort, InfrastructurePort {

    /**
     * 校验匿名访客的公开只读资源权限。
     */
    @Override
    @RequirePermission(value = ContentAuthorizationAppPort.RESOURCE_PUBLIC_READ,
            subject = AuthConstantsDomainValueObj.ANONYMOUS_USER_ID)
    public void checkAccess() {
        // 权限校验由 {@link com.drizzlepal.commons.security.aspect.PermissionAspect} 完成
    }

}
