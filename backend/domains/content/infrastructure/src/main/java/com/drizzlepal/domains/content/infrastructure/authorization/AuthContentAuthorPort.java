package com.drizzlepal.domains.content.infrastructure.authorization;

import jakarta.annotation.Resource;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.command.ApiGetUsersByIdsCommand;
import com.drizzlepal.domains.auth.api.result.ApiUserBriefResult;
import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPort;

/**
 * 基于 auth 域 AuthApiService 门面的内容作者展示名端口实现（单体形态同进程注入本地 bean；
 * 微服务形态可参照 {@link AuthContentAuthorizationPort} 补 Profile 化 Dubbo Reference）。
 */
@Component
public class AuthContentAuthorPort implements ContentAuthorPort {

    @Resource
    private AuthApiService authApiService;

    @Override
    public Map<String, String> displayNames(Collection<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        try {
            return authApiService.getUserBriefs(new ApiGetUsersByIdsCommand(List.copyOf(userIds))).stream()
                    .collect(Collectors.toMap(ApiUserBriefResult::getId, ApiUserBriefResult::getUsername, (a, b) -> a));
        } catch (Exception e) {
            return Map.of();
        }
    }

}
