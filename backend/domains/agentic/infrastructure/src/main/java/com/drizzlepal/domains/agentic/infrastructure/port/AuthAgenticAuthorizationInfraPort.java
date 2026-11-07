package com.drizzlepal.domains.agentic.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.agentic.application.port.AgenticAuthorizationAppPort;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

/**
 * 基于 Dubbo AuthRpcApi 的 Agentic 域授权端口实现。
 */
@Component
public class AuthAgenticAuthorizationInfraPort implements AgenticAuthorizationAppPort, InfrastructurePort {

    /** Auth Dubbo RPC 服务接口，用于资源访问授权查询。 */
    @Resource
    private AuthRpcApi authApiService;

    @Override
    public void ensureResourceGranted(String userId, String resourceId) {
        if (!isResourceGranted(userId, resourceId)) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
    }

    @Override
    public boolean isResourceGranted(String userId, String resourceId) {
        ResourceAccessRpcApiResult result = authApiService
                .resolveResourceAccess(new ResolveResourceAccessRpcApiCommand(userId, resourceId));
        return result != null && result.isGranted();
    }
}