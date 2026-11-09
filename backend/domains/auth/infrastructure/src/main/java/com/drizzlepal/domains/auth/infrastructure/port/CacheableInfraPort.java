package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.auth.application.model.AuthCacheNamesAppModel;
import com.drizzlepal.domains.auth.application.model.CachedAccessAppModel;
import com.drizzlepal.domains.auth.application.port.CacheableAppPort;

@Component
public class CacheableInfraPort implements CacheableAppPort, InfrastructurePort {

    /** 权限访问缓存。 */
    private final Cache cache;

    /** 构造CacheableInfraPort。 */
    public CacheableInfraPort(CacheManager cacheManager) {
        this.cache = cacheManager.getCache(AuthCacheNamesAppModel.RESOURCE_ACCESS);
    }

    @Override
    public void put(String accessKey, CachedAccessAppModel cachedAccess) {
        cache.put(accessKey, cachedAccess);
    }

    @Override
    public Optional<CachedAccessAppModel> get(String accessKey, Class<CachedAccessAppModel> class1) {
        return cache.get(accessKey, class1);
    }

}
