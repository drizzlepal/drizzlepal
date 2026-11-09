package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.Set;

import com.drizzlepal.domains.auth.application.dto.DataScopeFilterAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto;
import com.drizzlepal.domains.auth.application.model.CachedAccessAppModel;
import com.drizzlepal.domains.auth.application.port.CacheableAppPort;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 授权服务缓存装饰器：缓存功能权限判定（布尔）、数据权限范围（枚举）与资源访问解析 （granted + 数据范围快照）结果，写路径失效由
 * {@link PermissionCacheInfraPort} 触发。
 */
public class CachingAuthorizationAppService implements AuthorizationAppService, ApplicationService {

    /**
     * 授权服务委托
     */
    private final AuthorizationAppService delegate;

    /**
     * 缓存端口
     */
    private final CacheableAppPort cacheablePort;

    /** 构造授权服务缓存装饰器：缓存功能权限判定（布尔）、数据权限范围（枚举）与资源访问解析 （granted + 数据范围快照）结果，写路径失效由{@link PermissionCacheInfraPort} 触发。 */
    public CachingAuthorizationAppService(AuthorizationAppService delegate, CacheableAppPort cacheablePort) {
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
        CachedAccessAppModel cached = cachedAccess(userId, resourceId);
        if (cached != null && cached.getGranted() != null) {
            return cached.getGranted();
        }
        boolean granted = delegate.isResourceGranted(userId, resourceId);
        cacheablePort.put(accessKey(userId, resourceId), new CachedAccessAppModel(granted, null, null, null, null, null,
                null, null, null, null, null, null, null));
        return granted;
    }

    @Override
    public DataScopeTypeDomainEnum resolveDataScope(String userId, String resourceId) {
        CachedAccessAppModel cached = cachedAccess(userId, resourceId);
        if (cached != null && cached.getDataScopeType() != null) {
            if ("DENIED".equals(cached.getDataScopeType())) {
                throw new AccessDeniedException("未配置数据权限策略: " + resourceId);
            }
            return DataScopeTypeDomainEnum.valueOf(cached.getDataScopeType());
        }
        try {
            DataScopeTypeDomainEnum resolved = delegate.resolveDataScope(userId, resourceId);
            cacheablePort.put(accessKey(userId, resourceId), new CachedAccessAppModel(null, resolved.name(), null, null,
                    null, null, null, null, null, null, null, null, null));
            return resolved;
        } catch (AccessDeniedException ex) {
            // 未配置策略属稳定事实，缓存空标记避免反复查库
            cacheablePort.put(accessKey(userId, resourceId), new CachedAccessAppModel(null, "DENIED", null, null, null,
                    null, null, null, null, null, null, null, null));
            throw ex;
        }
    }

    @Override
    public void ensureUserScope(String operatorId, String targetUserId, String resourceId) {
        ensureResourceGranted(operatorId, resourceId);
        DataScopeTypeDomainEnum dataScopeType = resolveDataScope(operatorId, resourceId);
        if (dataScopeType == DataScopeTypeDomainEnum.SELF && !operatorId.equals(targetUserId)) {
            throw new AccessDeniedException("仅允许操作自己的用户数据");
        }
    }

    @Override
    public DataScopeFilterAppDto resolveDataScopeFilter(String userId, String resourceId) {
        ResourceAccessAppDto result = resolveResourceAccess(userId, resourceId);
        if (!result.isGranted()) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
        if (result.getDataScope() == null) {
            return DataScopeFilterAppDto.allowAll();
        }
        var scope = result.getDataScope();
        return new DataScopeFilterAppDto(scope.isSelfOnly(), scope.getCategoryBlacklist(), scope.getTagBlacklist(),
                scope.getOrganizationBlacklist(), scope.getOwnerBlacklist(), scope.getResourceTypeBlacklist());
    }

    @Override
    public ResourceAccessAppDto resolveResourceAccess(String userId, String resourceId) {
        CachedAccessAppModel cached = cachedAccess(userId, resourceId);
        if (cached != null && cached.getGranted() != null) {
            return toResult(cached);
        }
        ResourceAccessAppDto result = delegate.resolveResourceAccess(userId, resourceId);
        cacheablePort.put(accessKey(userId, resourceId), fromResult(result));
        return result;
    }

    private CachedAccessAppModel cachedAccess(String userId, String resourceId) {
        return cacheablePort.get(accessKey(userId, resourceId), CachedAccessAppModel.class).orElseGet(() -> null);
    }

    private String accessKey(String userId, String resourceId) {
        return userId + ":" + resourceId;
    }

    private ResourceAccessAppDto toResult(CachedAccessAppModel cached) {
        if (!Boolean.TRUE.equals(cached.getGranted())) {
            return new ResourceAccessAppDto(false, null);
        }
        if (cached.getSelfOnly() == null) {
            return new ResourceAccessAppDto(true, null);
        }
        return new ResourceAccessAppDto(true,
                new com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScopeDomainValueObj(
                        Boolean.parseBoolean(cached.getSelfOnly()), orEmpty(cached.getCategoryWhitelist()),
                        orEmpty(cached.getCategoryBlacklist()), orEmpty(cached.getTagWhitelist()),
                        orEmpty(cached.getTagBlacklist()), orEmpty(cached.getOrganizationWhitelist()),
                        orEmpty(cached.getOrganizationBlacklist()), orEmpty(cached.getOwnerWhitelist()),
                        orEmpty(cached.getOwnerBlacklist()), orEmpty(cached.getResourceTypeWhitelist()),
                        orEmpty(cached.getResourceTypeBlacklist())));
    }

    private CachedAccessAppModel fromResult(ResourceAccessAppDto result) {
        if (!result.isGranted()) {
            return new CachedAccessAppModel(false, null, null, null, null, null, null, null, null, null, null, null,
                    null);
        }
        com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScopeDomainValueObj scope = result
                .getDataScope();
        if (scope == null) {
            return new CachedAccessAppModel(true, null, null, null, null, null, null, null, null, null, null, null,
                    null);
        }
        return new CachedAccessAppModel(true, null, String.valueOf(scope.isSelfOnly()), scope.getCategoryWhitelist(),
                scope.getCategoryBlacklist(), scope.getTagWhitelist(), scope.getTagBlacklist(),
                scope.getOrganizationWhitelist(), scope.getOrganizationBlacklist(), scope.getOwnerWhitelist(),
                scope.getOwnerBlacklist(), scope.getResourceTypeWhitelist(), scope.getResourceTypeBlacklist());
    }

    private Set<String> orEmpty(Set<String> values) {
        return values == null ? Set.of() : new LinkedHashSet<>(values);
    }

}
