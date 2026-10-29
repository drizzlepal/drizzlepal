package com.drizzlepal.domains.auth.infrastructure.port;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.auth.application.model.AuthCacheNames;
import com.drizzlepal.domains.auth.application.model.CachedAccess;
import com.drizzlepal.domains.auth.application.port.CacheablePort;

@Component
public class CacheablePortImpl implements CacheablePort {

    private final Cache cache;

    public CacheablePortImpl(CacheManager cacheManager) {
        this.cache = cacheManager.getCache(AuthCacheNames.RESOURCE_ACCESS);
    }

    @Override
    public void put(String accessKey, CachedAccess cachedAccess) {
        cache.put(accessKey, cachedAccess);
    }

    @Override
    public Optional<CachedAccess> get(String accessKey, Class<CachedAccess> class1) {
        return cache.get(accessKey, class1);
    }

}
