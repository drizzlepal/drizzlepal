package com.drizzlepal.domains.auth.infrastructure.cache;

import java.util.LinkedHashSet;
import java.util.Set;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.authorization.DataScopeFilter;
import com.drizzlepal.domains.auth.application.authorization.ResourceAccessResult;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

/**
 * 授权服务缓存装饰器：缓存功能权限判定（布尔）、数据权限范围（枚举）与资源访问解析
 * （granted + 数据范围快照）结果，写路径失效由 {@link PermissionCachePortImpl} 触发。
 */
public class CachingAuthorizationService implements AuthorizationService {

    private final AuthorizationService delegate;

    private final Cache resourceAccessCache;

    /**
     * 构造授权服务缓存装饰器。
     *
     * @param delegate
     *        真实授权服务
     * @param cacheManager
     *        缓存管理器
     */
    public CachingAuthorizationService(AuthorizationService delegate, CacheManager cacheManager) {
        this.delegate = delegate;
        this.resourceAccessCache = cacheManager.getCache(AuthCacheNames.RESOURCE_ACCESS);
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
        resourceAccessCache.put(accessKey(userId, resourceId),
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
            resourceAccessCache.put(accessKey(userId, resourceId),
                    new CachedAccess(null, resolved.name(), null, null, null, null, null, null, null, null, null, null,
                            null));
            return resolved;
        } catch (AccessDeniedException ex) {
            // 未配置策略属稳定事实，缓存空标记避免反复查库
            resourceAccessCache.put(accessKey(userId, resourceId),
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
        resourceAccessCache.put(accessKey(userId, resourceId), fromResult(result));
        return result;
    }

    private CachedAccess cachedAccess(String userId, String resourceId) {
        return resourceAccessCache.get(accessKey(userId, resourceId), CachedAccess.class).orElse(null);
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
        return new ResourceAccessResult(true, new com.drizzlepal.domains.auth.application.authorization.DataAccessScope(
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
        com.drizzlepal.domains.auth.application.authorization.DataAccessScope scope = result.getDataScope();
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

    /**
     * 资源访问缓存值（JSON 可序列化快照；按缓存场景填充其中一组字段）。
     *
     * @param granted
     *        功能权限判定（null 表示未缓存该判定）
     * @param dataScopeType
     *        数据权限范围枚举名，"DENIED" 表示未配置策略；仅数据范围解析缓存时使用
     * @param selfOnly
     *        数据范围 selfOnly 快照（"true"/"false"）；仅资源访问解析缓存时使用
     * @param categoryWhitelist
     *        类别白名单
     * @param categoryBlacklist
     *        类别黑名单
     * @param tagWhitelist
     *        标签白名单
     * @param tagBlacklist
     *        标签黑名单
     */
    record CachedAccess(Boolean granted, String dataScopeType, String selfOnly, Set<String> categoryWhitelist,
            Set<String> categoryBlacklist, Set<String> tagWhitelist, Set<String> tagBlacklist,
            Set<String> organizationWhitelist, Set<String> organizationBlacklist, Set<String> ownerWhitelist,
            Set<String> ownerBlacklist, Set<String> resourceTypeWhitelist, Set<String> resourceTypeBlacklist) {
    }

}
