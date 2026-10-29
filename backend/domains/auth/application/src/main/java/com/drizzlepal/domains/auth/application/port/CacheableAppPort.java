package com.drizzlepal.domains.auth.application.port;

import java.util.Optional;

import com.drizzlepal.domains.auth.application.model.CachedAccessAppModel;
import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface CacheableAppPort extends ApplicationPort {

    void put(String accessKey, CachedAccessAppModel cachedAccess);

    Optional<CachedAccessAppModel> get(String accessKey, Class<CachedAccessAppModel> class1);

}
