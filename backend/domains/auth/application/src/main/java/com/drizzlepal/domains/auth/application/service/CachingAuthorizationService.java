package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.Set;

import com.drizzlepal.domains.auth.application.dto.DataScopeFilter;
import com.drizzlepal.domains.auth.application.dto.ResourceAccessResult;
import com.drizzlepal.domains.auth.application.model.CachedAccess;
import com.drizzlepal.domains.auth.application.port.CacheablePort;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

/**
 * 授权服务缓存装饰器：缓存功能权限判定（布尔）、数据权限范围（枚举）与资源访问解析 （granted + 数据范围快照）结果，写路径失效由
 * {@link PermissionCachePortImpl} 触发。
 */
public class CachingAuthorizationService implements AuthorizationService {

    private final AuthorizationService delegate;

    private final CacheablePort cacheablePort;

    public CachingAuthorizationService(AuthorizationService delegate, CacheablePort cacheablePort) {
        this.delegate = delegate;
        this.cacheablePort = cacheablePort;
    }

    @Override
    public void ensureResourceGranted(String userId, String resourceId) {
        if (!isResourceGranted(userId, resourceId)) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
    }

    @Override
    public boolean isResourceGranted(String userId, String resourceId) {
        CachedAccess cached = cachedAccess(userId, resourceId);
        if (cached != null && cached.granted() != null) {
            return cached.granted();
        }
        boolean granted = delegate.isResourceGranted(userId, resourceId);
        cacheablePort.put(accessKey(userId, resourceId),
                new CachedAccess(granted, null, null, null, null, null, null, null, null, null, null, null, null));
        return granted;
    }

    @Override
    public DataScopeType resolveDataScope(String userId, String resourceId) {
        CachedAccess cached = cachedAccess(userId, resourceId);
        if (cached != null && cached.dataScopeType() != null) {
            if ("DENIED".equals(cached.dataScopeType())) {
                throw new AccessDeniedException("未配置数据权限策略: " + resourceId);
            }
            return DataScopeType.valueOf(cached.dataScopeType());
        }
        try {
            DataScopeType resolved = delegate.resolveDataScope(userId, resourceId);
            cacheablePort.put(accessKey(userId, resourceId), new CachedAccess(null, resolved.name(), null, null, null,
                    null, null, null, null, null, null, null, null));
            return resolved;
        } catch (AccessDeniedException ex) {
            // 未配置策略属稳定事实，缓存空标记避免反复查库
            cacheablePort.put(accessKey(userId, resourceId),
                    new CachedAccess(null, "DENIED", null, null, null, null, null, null, null, null, null, null, null));
            throw ex;
        }
    }

    @Override
    public void ensureUserScope(String operatorId, String targetUserId, String resourceId) {
        ensureResourceGranted(operatorId, resourceId);
        DataScopeType dataScopeType = resolveDataScope(operatorId, resourceId);
        if (dataScopeType == DataScopeType.SELF && !operatorId.equals(targetUserId)) {
            throw new AccessDeniedException("仅允许操作自己的用户数据");
        }
    }

    @Override
    public DataScopeFilter resolveDataScopeFilter(String userId, String resourceId) {
        ResourceAccessResult result = resolveResourceAccess(userId, resourceId);
        if (!result.isGranted()) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
        if (result.getDataScope() == null) {
            return DataScopeFilter.allowAll();
        }
        var scope = result.getDataScope();
        return new DataScopeFilter(scope.isSelfOnly(), scope.getCategoryBlacklist(), scope.getTagBlacklist(),
                scope.getOrganizationBlacklist(), scope.getOwnerBlacklist(), scope.getResourceTypeBlacklist());
    }

    @Override
    public ResourceAccessResult resolveResourceAccess(String userId, String resourceId) {
        CachedAccess cached = cachedAccess(userId, resourceId);
        if (cached != null && cached.granted() != null) {
            return toResult(cached);
        }
        ResourceAccessResult result = delegate.resolveResourceAccess(userId, resourceId);
        cacheablePort.put(accessKey(userId, resourceId), fromResult(result));
        return result;
    }

    private CachedAccess cachedAccess(String userId, String resourceId) {
        return cacheablePort.get(accessKey(userId, resourceId), CachedAccess.class).orElse(null);
    }

    private String accessKey(String userId, String resourceId) {
        return userId + ":" + resourceId;
    }

    private ResourceAccessResult toResult(CachedAccess cached) {
        if (!Boolean.TRUE.equals(cached.granted())) {
            return new ResourceAccessResult(false, null);
        }
        if (cached.selfOnly() == null) {
            return new ResourceAccessResult(true, null);
        }
        return new ResourceAccessResult(true, new com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScope(
                Boolean.parseBoolean(cached.selfOnly()), orEmpty(cached.categoryWhitelist()),
                orEmpty(cached.categoryBlacklist()), orEmpty(cached.tagWhitelist()), orEmpty(cached.tagBlacklist()),
                orEmpty(cached.organizationWhitelist()), orEmpty(cached.organizationBlacklist()),
                orEmpty(cached.ownerWhitelist()), orEmpty(cached.ownerBlacklist()),
                orEmpty(cached.resourceTypeWhitelist()), orEmpty(cached.resourceTypeBlacklist())));
    }

    private CachedAccess fromResult(ResourceAccessResult result) {
        if (!result.isGranted()) {
            return new CachedAccess(false, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScope scope = result.getDataScope();
        if (scope == null) {
            return new CachedAccess(true, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        return new CachedAccess(true, null, String.valueOf(scope.isSelfOnly()), scope.getCategoryWhitelist(),
                scope.getCategoryBlacklist(), scope.getTagWhitelist(), scope.getTagBlacklist(),
                scope.getOrganizationWhitelist(), scope.getOrganizationBlacklist(), scope.getOwnerWhitelist(),
                scope.getOwnerBlacklist(), scope.getResourceTypeWhitelist(), scope.getResourceTypeBlacklist());
    }

    private Set<String> orEmpty(Set<String> values) {
        return values == null ? Set.of() : new LinkedHashSet<>(values);
    }

}
