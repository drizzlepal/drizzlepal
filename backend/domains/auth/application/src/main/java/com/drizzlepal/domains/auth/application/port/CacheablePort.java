package com.drizzlepal.domains.auth.application.port;

import java.util.Optional;

import com.drizzlepal.domains.auth.application.model.CachedAccess;

public interface CacheablePort {

    void put(String accessKey, CachedAccess cachedAccess);

    Optional<CachedAccess> get(String accessKey, Class<CachedAccess> class1);

}
