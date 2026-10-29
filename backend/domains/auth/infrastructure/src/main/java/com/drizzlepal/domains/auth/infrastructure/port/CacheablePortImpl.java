package com.drizzlepal.domains.auth.infrastructure.port;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.auth.application.model.AuthCacheNamesAppModel;
import com.drizzlepal.domains.auth.application.model.CachedAccessAppModel;
import com.drizzlepal.domains.auth.application.port.CacheableAppPort;

@Component
public class CacheablePortImpl implements CacheableAppPort {

    private final Cache cache;

    public CacheablePortImpl(CacheManager cacheManager) {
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
