package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.util.LinkedHashSet;
import java.util.Set;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.auth.application.model.AuthCacheNamesAppModel;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;

/**
 * 权限查询仓储缓存装饰器：缓存用户角色/权限/资源集合（两次读之间免 N+1 查库）， 未命中时委托真实仓储并回填。失效由
 * {@link PermissionCacheInfraPort} 在写路径触发。
 */
public class CachingAuthQueryRepositoryInfraRepository
        implements AuthQueryRepositoryDomainRepository, InfrastructureRepository {

    /** 真实权限查询仓储。 */
    private final AuthQueryRepositoryDomainRepository delegate;

    /** 角色 ID 集合缓存。 */
    private final Cache roleIdsCache;

    /** 权限 ID 集合缓存。 */
    private final Cache permissionIdsCache;

    /** 资源 ID 集合缓存。 */
    private final Cache resourceIdsCache;

    /**
     * 构造权限查询缓存装饰器。
     *
     * @param delegate     真实权限查询仓储
     * @param cacheManager 缓存管理器
     */
    public CachingAuthQueryRepositoryInfraRepository(AuthQueryRepositoryDomainRepository delegate,
            CacheManager cacheManager) {
        this.delegate = delegate;
        this.roleIdsCache = cacheManager.getCache(AuthCacheNamesAppModel.ROLE_IDS);
        this.permissionIdsCache = cacheManager.getCache(AuthCacheNamesAppModel.PERMISSION_IDS);
        this.resourceIdsCache = cacheManager.getCache(AuthCacheNamesAppModel.RESOURCE_IDS);
    }

    @Override
    public Set<PermissionIdDomainValueObj> findPermissionIdsByUserId(UserIdDomainValueObj userId) {
        Set<String> cached = permissionIdsCache.get(userId.getValue(), String.class).map(this::toIdSet)
                .orElseGet(() -> null);
        if (cached != null) {
            return toPermissionIds(cached);
        }
        Set<PermissionIdDomainValueObj> loaded = delegate.findPermissionIdsByUserId(userId);
        permissionIdsCache.put(userId.getValue(), fromIds(loaded, PermissionIdDomainValueObj::getValue));
        return loaded;
    }

    @Override
    public Set<RoleIdDomainValueObj> findRoleIdsByUserId(UserIdDomainValueObj userId) {
        Set<String> cached = roleIdsCache.get(userId.getValue(), String.class).map(this::toIdSet).orElseGet(() -> null);
        if (cached != null) {
            return toRoleIds(cached);
        }
        Set<RoleIdDomainValueObj> loaded = delegate.findRoleIdsByUserId(userId);
        roleIdsCache.put(userId.getValue(), fromIds(loaded, RoleIdDomainValueObj::getValue));
        return loaded;
    }

    @Override
    public Set<ResourceIdDomainValueObj> findResourceIdsByUserId(UserIdDomainValueObj userId) {
        Set<String> cached = resourceIdsCache.get(userId.getValue(), String.class).map(this::toIdSet)
                .orElseGet(() -> null);
        if (cached != null) {
            return toResourceIds(cached);
        }
        Set<ResourceIdDomainValueObj> loaded = delegate.findResourceIdsByUserId(userId);
        resourceIdsCache.put(userId.getValue(), fromIds(loaded, ResourceIdDomainValueObj::getValue));
        return loaded;
    }

    @Override
    public boolean existsActiveSession(SessionIdDomainValueObj sessionId) {
        return delegate.existsActiveSession(sessionId);
    }

    /** 失效单个用户的角色/权限/资源集合缓存（由 {@link PermissionCacheInfraPort} 调用）。 */
    public void evictUser(String userId) {
        roleIdsCache.evict(userId);
        permissionIdsCache.evict(userId);
        resourceIdsCache.evict(userId);
    }

    /** 失效全部权限集合缓存。 */
    public void evictAll() {
        roleIdsCache.clear();
        permissionIdsCache.clear();
        resourceIdsCache.clear();
    }

    private <T> String fromIds(Set<T> ids, java.util.function.Function<T, String> extractor) {
        StringBuilder builder = new StringBuilder();
        for (T id : ids) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(extractor.apply(id));
        }
        return builder.toString();
    }

    private Set<String> toIdSet(String value) {
        Set<String> ids = new LinkedHashSet<>();
        for (String id : value.split(",")) {
            if (!id.isBlank()) {
                ids.add(id);
            }
        }
        return ids;
    }

    private Set<RoleIdDomainValueObj> toRoleIds(Set<String> ids) {
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>();
        for (String id : ids) {
            roleIds.add(new RoleIdDomainValueObj(id));
        }
        return roleIds;
    }

    private Set<PermissionIdDomainValueObj> toPermissionIds(Set<String> ids) {
        Set<PermissionIdDomainValueObj> permissionIds = new LinkedHashSet<>();
        for (String id : ids) {
            permissionIds.add(new PermissionIdDomainValueObj(id));
        }
        return permissionIds;
    }

    private Set<ResourceIdDomainValueObj> toResourceIds(Set<String> ids) {
        Set<ResourceIdDomainValueObj> resourceIds = new LinkedHashSet<>();
        for (String id : ids) {
            resourceIds.add(new ResourceIdDomainValueObj(id));
        }
        return resourceIds;
    }

}
