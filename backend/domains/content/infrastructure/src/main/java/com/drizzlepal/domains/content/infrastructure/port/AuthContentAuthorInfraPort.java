package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import jakarta.annotation.Resource;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.GetUsersByIdsRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.UserBriefRpcApiResult;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPortDomainPort;

/**
 * 基于 auth 域 AuthRpcApi 门面的内容作者展示名端口实现（单体形态同进程注入本地 bean； 微服务形态可参照
 * {@link AuthContentAuthorizationInfraPort} 补 Profile 化 Dubbo Reference）。
 */
@Component
public class AuthContentAuthorInfraPort implements ContentAuthorPortDomainPort, InfrastructurePort {

    /** Auth RPC 服务代理。 */
    @Resource
    private AuthRpcApi authApiService;

    @Override
    public Map<String, String> displayNames(Collection<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        try {
            return authApiService.getUserBriefs(new GetUsersByIdsRpcApiCommand(List.copyOf(userIds))).stream().collect(
                    Collectors.toMap(UserBriefRpcApiResult::getId, UserBriefRpcApiResult::getUsername, (a, b) -> a));
        } catch (Exception e) {
            return Map.of();
        }
    }

}
