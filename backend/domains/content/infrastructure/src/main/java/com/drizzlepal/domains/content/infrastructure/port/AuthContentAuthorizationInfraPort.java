package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.content.application.port.ContentAuthorizationAppPort;

/**
 * 基于 auth 域 AuthRpcApi 门面的 content 域授权端口实现（单体形态同进程注入本地 bean； 微服务形态可参照
 * AgenticDubboInfraConfig 补 Profile 化 Dubbo Reference）。
 */
@Component
public class AuthContentAuthorizationInfraPort implements ContentAuthorizationAppPort, InfrastructurePort {

    /** Auth RPC 服务代理。 */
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
        try {
            ResourceAccessRpcApiResult result = authApiService
                    .resolveResourceAccess(new ResolveResourceAccessRpcApiCommand(userId, resourceId));
            return result != null && result.isGranted();
        } catch (Exception e) {
            return false;
        }
    }

}
