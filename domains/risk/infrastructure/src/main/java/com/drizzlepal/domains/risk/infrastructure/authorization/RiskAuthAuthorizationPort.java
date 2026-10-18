package com.drizzlepal.domains.risk.infrastructure.authorization;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.command.ApiResolveResourceAccessCommand;
import com.drizzlepal.domains.auth.api.result.ApiResourceAccessResult;
import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.port.AbstractApplicationPort;
import com.drizzlepal.domains.risk.application.authorization.RiskAuthorizationPort;

/**
 * 基于 Dubbo AuthApiService 的 risk 域授权端口实现。
 */
@Component
public class RiskAuthAuthorizationPort extends AbstractApplicationPort
        implements RiskAuthorizationPort {

    @Resource
    private AuthApiService authApiService;

    @Override
    public void ensureResourceGranted(String userId, String resourceId) {
        if (!isResourceGranted(userId, resourceId)) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
    }

    @Override
    public boolean isResourceGranted(String userId, String resourceId) {
        ApiResourceAccessResult result = authApiService.resolveResourceAccess(
                new ApiResolveResourceAccessCommand(userId, resourceId));
        return result != null && result.isGranted();
    }
}
