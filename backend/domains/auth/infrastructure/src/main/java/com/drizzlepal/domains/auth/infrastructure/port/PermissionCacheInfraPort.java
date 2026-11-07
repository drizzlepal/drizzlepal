package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.auth.application.model.AuthCacheNamesAppModel;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.infrastructure.persistence.repository.CachingAuthQueryRepositoryInfraRepository;

/**
 * 权限缓存失效端口实现：按用户失效集合类缓存，全局变更时清空全部权限缓存。
 */
public class PermissionCacheInfraPort implements PermissionCachePortDomainPort, InfrastructurePort {

    /** 权限查询缓存装饰器（提供集合类缓存失效）。 */
    private final CachingAuthQueryRepositoryInfraRepository cachingAuthQueryRepository;

    /** 资源访问缓存。 */
    private final Cache resourceAccessCache;

    /**
     * 构造权限缓存失效端口实现。
     *
     * @param cachingAuthQueryRepository
     *        权限查询缓存装饰器（提供集合类缓存失效）
     * @param cacheManager
     *        缓存管理器
     */
    public PermissionCacheInfraPort(CachingAuthQueryRepositoryInfraRepository cachingAuthQueryRepository,
            CacheManager cacheManager) {
        this.cachingAuthQueryRepository = cachingAuthQueryRepository;
        this.resourceAccessCache = cacheManager.getCache(AuthCacheNamesAppModel.RESOURCE_ACCESS);
    }

    @Override
    public void evictUser(String userId) {
        cachingAuthQueryRepository.evictUser(userId);
        resourceAccessCache.clear();
    }

    @Override
    public void evictAll() {
        cachingAuthQueryRepository.evictAll();
        resourceAccessCache.clear();
    }

}
