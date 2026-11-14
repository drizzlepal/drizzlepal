package com.drizzlepal.domains.auth.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.infrastructure.persistence.repository.CachingAuthQueryRepositoryInfraRepository;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.auth.application.model.AuthCacheNamesAppModel;

/**
 * {@link PermissionCacheInfraPort} 单元测试（Mockito，不依赖缓存组件）：权限缓存失效端口的
 * evictUser/evictAll。
 */
class PermissionCacheInfraPortTest {

    private CachingAuthQueryRepositoryInfraRepository cachingAuthQueryRepository;
    private CacheManager cacheManager;
    private Cache cache;
    private PermissionCacheInfraPort port;

    @BeforeEach
    void setUp() {
        cachingAuthQueryRepository = mock(CachingAuthQueryRepositoryInfraRepository.class);
        cacheManager = mock(CacheManager.class);
        cache = mock(Cache.class);
        when(cacheManager.getCache(AuthCacheNamesAppModel.RESOURCE_ACCESS)).thenReturn(cache);
        port = new PermissionCacheInfraPort(cachingAuthQueryRepository, cacheManager);
    }

    @Test
    void evictUser_evictsAndClearsCache() {
        TestIo.input("userId", "user-1");
        assertDoesNotThrow(() -> port.evictUser("user-1"));

        TestIo.output("evicted", true);
        verify(cachingAuthQueryRepository).evictUser("user-1");
        verify(cache).clear();
    }

    @Test
    void evictAll_evictsAndClearsCache() {
        TestIo.input("invoked", true);
        assertDoesNotThrow(() -> port.evictAll());

        TestIo.output("evicted", true);
        verify(cachingAuthQueryRepository).evictAll();
        verify(cache).clear();
    }
}
