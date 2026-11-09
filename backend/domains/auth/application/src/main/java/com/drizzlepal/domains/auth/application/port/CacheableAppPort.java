package com.drizzlepal.domains.auth.application.port;

import java.util.Optional;

import com.drizzlepal.domains.auth.application.model.CachedAccessAppModel;
import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface CacheableAppPort extends ApplicationPort {

    /** 缓存访问数据。 */
    void put(String accessKey, CachedAccessAppModel cachedAccess);

    /** 查询缓存访问数据。 */
    Optional<CachedAccessAppModel> get(String accessKey, Class<CachedAccessAppModel> class1);

}
