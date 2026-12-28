package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.tool.application.port.ToolAuthorizationAppPort;

/**
 * 工具域授权端口实现：经 Dubbo 调用 auth 域的授权查询门面做资源级鉴权。
 */
@Component
public class AuthToolAuthorizationInfraPort implements ToolAuthorizationAppPort, InfrastructurePort {

    /** auth 域 RPC 接口，用于资源级鉴权查询。 */
    @Resource
    private AuthRpcApi authApiService;

    /**
     * 判定用户在指定资源下是否有权访问。
     *
     * @param userId     操作人
     * @param resourceId 动作级资源码
     * @return 是否有权
     */
    public boolean isResourceGranted(String userId, String resourceId) {
        ResourceAccessRpcApiResult result = authApiService
                .resolveResourceAccess(new ResolveResourceAccessRpcApiCommand(userId, resourceId));
        return result.isGranted();
    }

}
