package com.drizzlepal.domains.auth.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.model.AuthCacheNamesAppModel;
import com.drizzlepal.domains.auth.application.model.CachedAccessAppModel;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;

/**
 * {@link CacheableInfraPort} 单元测试（Mockito，不依赖缓存组件）：资源访问缓存的 put/get。
 */
class CacheableInfraPortTest {

    private CacheManager cacheManager;
    private Cache cache;
    private CacheableInfraPort port;

    @BeforeEach
    void setUp() {
        cacheManager = mock(CacheManager.class);
        cache = mock(Cache.class);
        when(cacheManager.getCache(AuthCacheNamesAppModel.RESOURCE_ACCESS)).thenReturn(cache);
        port = new CacheableInfraPort(cacheManager);
    }

    @Test
    void put_and_get_roundTrip() {
        CachedAccessAppModel model = new CachedAccessAppModel(Boolean.TRUE, "ALL", "false",
                null, null, null, null, null, null, null, null, null, null);

        TestIo.input("accessKey", "user-1:resource-1");
        port.put("user-1:resource-1", model);

        TestIo.output("put", true);
        verify(cache).put("user-1:resource-1", model);

        when(cache.get("user-1:resource-1", CachedAccessAppModel.class))
                .thenReturn(Optional.of(model));
        Optional<CachedAccessAppModel> result = port.get("user-1:resource-1", CachedAccessAppModel.class);

        TestIo.output("present", result.isPresent());
        assertNotNull(result);
        assertEquals(true, result.get().getGranted());
        verify(cache).get("user-1:resource-1", CachedAccessAppModel.class);
    }

    @Test
    void get_missing_returnsEmpty() {
        when(cache.get("missing", CachedAccessAppModel.class))
                .thenReturn(Optional.empty());

        TestIo.input("accessKey", "missing");
        Optional<CachedAccessAppModel> result = port.get("missing", CachedAccessAppModel.class);

        TestIo.output("present", result.isPresent());
        assertNull(result.orElse(null));
        verify(cache).get("missing", CachedAccessAppModel.class);
    }
}
