package com.drizzlepal.domains.tag.infrastructure.authorization;

import java.util.Collection;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.command.ApiResolveResourceAccessCommand;
import com.drizzlepal.domains.auth.api.result.ApiResourceAccessResult;
import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.port.AbstractApplicationPort;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;

@Component
public class AuthTagAuthorizationPort extends AbstractApplicationPort implements TagAuthorizationPort {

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
        return resolve(userId, resourceId).isGranted();
    }

    @Override
    public TagDataScopeResult resolveDataScope(String userId, String resourceId) {
        ApiResourceAccessResult result = resolve(userId, resourceId);
        if (!result.isGranted()) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
        if (!result.isScopeConfigured()) {
            throw new AccessDeniedException("未配置数据权限策略: " + resourceId);
        }
        return new TagDataScopeResult(userId, result.isSelfOnly(), setOf(result.getCategoryWhitelist()),
                setOf(result.getCategoryBlacklist()), setOf(result.getTagWhitelist()), setOf(result.getTagBlacklist()));
    }

    @Override
    public void ensureTagInScope(String operatorId, String tagId, Collection<String> categoryIds, String createdBy,
            String resourceId) {
        TagDataScopeResult scope = resolveDataScope(operatorId, resourceId);
        boolean allowed = com.drizzlepal.domains.auth.api.result.ApiResourceAccessDecision.allowsTag(
                scope.isSelfOnly(), operatorId, tagId, categoryIds, scope.getCategoryWhitelist(),
                scope.getCategoryBlacklist(), scope.getTagWhitelist(), scope.getTagBlacklist(), createdBy);
        if (!allowed) {
            throw new AccessDeniedException("仅允许操作授权范围内的标签数据");
        }
    }

    @Override
    public void ensureTagCategoryInScope(String operatorId, String categoryId, String createdBy, String resourceId) {
        TagDataScopeResult scope = resolveDataScope(operatorId, resourceId);
        boolean allowed = com.drizzlepal.domains.auth.api.result.ApiResourceAccessDecision.allowsTagCategory(
                scope.isSelfOnly(), operatorId, categoryId, scope.getCategoryWhitelist(),
                scope.getCategoryBlacklist(), createdBy);
        if (!allowed) {
            throw new AccessDeniedException("仅允许操作授权范围内的标签类别数据");
        }
    }

    private java.util.Set<String> setOf(java.util.List<String> values) {
        return values == null ? java.util.Set.of() : new java.util.LinkedHashSet<>(values);
    }

    private ApiResourceAccessResult resolve(String userId, String resourceId) {
        return authApiService.resolveResourceAccess(new ApiResolveResourceAccessCommand(userId, resourceId));
    }

}
