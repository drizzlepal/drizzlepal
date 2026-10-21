package com.drizzlepal.domains.content.infrastructure.authorization;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.command.ApiResolveResourceAccessCommand;
import com.drizzlepal.domains.auth.api.result.ApiResourceAccessResult;
import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.common.application.port.AbstractApplicationPort;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.content.application.authorization.ContentAuthorizationPort;

/**
 * 基于 auth 域 AuthApiService 门面的 content 域授权端口实现（单体形态同进程注入本地 bean；
 * 微服务形态可参照 AgenticDubboReferenceConfig 补 Profile 化 Dubbo Reference）。
 */
@Component
public class AuthContentAuthorizationPort extends AbstractApplicationPort implements ContentAuthorizationPort {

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
        try {
            ApiResourceAccessResult result = authApiService
                    .resolveResourceAccess(new ApiResolveResourceAccessCommand(userId, resourceId));
            return result != null && result.isGranted();
        } catch (Exception e) {
            return false;
        }
    }

}
