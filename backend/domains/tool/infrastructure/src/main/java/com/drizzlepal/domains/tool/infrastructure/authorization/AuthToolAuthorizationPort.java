package com.drizzlepal.domains.tool.infrastructure.authorization;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.command.ApiResolveResourceAccessCommand;
import com.drizzlepal.domains.auth.api.result.ApiResourceAccessResult;
import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.port.AbstractApplicationPort;
import com.drizzlepal.domains.tool.application.authorization.ToolAuthorizationPort;

/**
 * 工具域授权端口实现：经 Dubbo 调用 auth 域的授权查询门面做资源级鉴权。
 */
@Component
public class AuthToolAuthorizationPort extends AbstractApplicationPort implements ToolAuthorizationPort {

    @Resource
    private AuthApiService authApiService;

    @Override
    public void ensureResourceGranted(String userId, String resourceId) {
        ApiResourceAccessResult result = authApiService
                .resolveResourceAccess(new ApiResolveResourceAccessCommand(userId, resourceId));
        if (!result.isGranted()) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
    }

    @Override
    public boolean isResourceGranted(String userId, String resourceId) {
        ApiResourceAccessResult result = authApiService
                .resolveResourceAccess(new ApiResolveResourceAccessCommand(userId, resourceId));
        return result.isGranted();
    }

}
