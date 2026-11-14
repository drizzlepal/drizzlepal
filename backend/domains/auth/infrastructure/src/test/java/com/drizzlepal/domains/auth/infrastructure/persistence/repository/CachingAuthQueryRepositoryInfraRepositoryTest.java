package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.model.AuthCacheNamesAppModel;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;

/**
 * {@link CachingAuthQueryRepositoryInfraRepository} 单元测试：缓存命中/未命中、失效、委托真实仓储。
 */
class CachingAuthQueryRepositoryInfraRepositoryTest {

    private AuthQueryRepositoryDomainRepository delegate;
    private CacheManager cacheManager;
    private Cache roleCache;
    private Cache permissionCache;
    private Cache resourceCache;
    private CachingAuthQueryRepositoryInfraRepository repository;

    @BeforeEach
    void setUp() {
        delegate = mock(AuthQueryRepositoryDomainRepository.class);
        cacheManager = mock(CacheManager.class);
        roleCache = mock(Cache.class);
        permissionCache = mock(Cache.class);
        resourceCache = mock(Cache.class);
        when(cacheManager.getCache(AuthCacheNamesAppModel.ROLE_IDS)).thenReturn(roleCache);
        when(cacheManager.getCache(AuthCacheNamesAppModel.PERMISSION_IDS)).thenReturn(permissionCache);
        when(cacheManager.getCache(AuthCacheNamesAppModel.RESOURCE_IDS)).thenReturn(resourceCache);
        repository = new CachingAuthQueryRepositoryInfraRepository(delegate, cacheManager);
    }

    @Test
    void findPermissionIdsByUserId_cacheHit_returnsCached() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("user-1");
        when(permissionCache.get("user-1", String.class))
                .thenReturn(Optional.of("perm-1,perm-2"));

        TestIo.input("userId", "user-1");
        Set<PermissionIdDomainValueObj> result = repository.findPermissionIdsByUserId(userId);

        TestIo.output("size", result.size());
        assertEquals(2, result.size());
        verify(delegate, org.mockito.Mockito.never()).findPermissionIdsByUserId(any());
    }

    @Test
    void findPermissionIdsByUserId_cacheMiss_loadsFromDelegate() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("user-1");
        when(permissionCache.get("user-1", String.class)).thenReturn(Optional.empty());
        when(delegate.findPermissionIdsByUserId(userId))
                .thenReturn(Set.of(new PermissionIdDomainValueObj("perm-1")));

        TestIo.input("userId", "user-1");
        Set<PermissionIdDomainValueObj> result = repository.findPermissionIdsByUserId(userId);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        verify(permissionCache).put(eq("user-1"), any(String.class));
    }

    @Test
    void findRoleIdsByUserId_cacheHit_returnsCached() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("user-1");
        when(roleCache.get("user-1", String.class)).thenReturn(Optional.of("role-1"));

        TestIo.input("userId", "user-1");
        Set<RoleIdDomainValueObj> result = repository.findRoleIdsByUserId(userId);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        verify(delegate, org.mockito.Mockito.never()).findRoleIdsByUserId(any());
    }

    @Test
    void findRoleIdsByUserId_cacheMiss_loadsFromDelegate() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("user-1");
        when(roleCache.get("user-1", String.class)).thenReturn(Optional.empty());
        when(delegate.findRoleIdsByUserId(userId))
                .thenReturn(Set.of(new RoleIdDomainValueObj("role-1")));

        TestIo.input("userId", "user-1");
        Set<RoleIdDomainValueObj> result = repository.findRoleIdsByUserId(userId);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        verify(roleCache).put(eq("user-1"), any(String.class));
    }

    @Test
    void findResourceIdsByUserId_cacheHit_returnsCached() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("user-1");
        when(resourceCache.get("user-1", String.class)).thenReturn(Optional.of("res-1"));

        TestIo.input("userId", "user-1");
        Set<ResourceIdDomainValueObj> result = repository.findResourceIdsByUserId(userId);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        verify(delegate, org.mockito.Mockito.never()).findResourceIdsByUserId(any());
    }

    @Test
    void findResourceIdsByUserId_cacheMiss_loadsFromDelegate() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("user-1");
        when(resourceCache.get("user-1", String.class)).thenReturn(Optional.empty());
        when(delegate.findResourceIdsByUserId(userId))
                .thenReturn(Set.of(new ResourceIdDomainValueObj("res-1")));

        TestIo.input("userId", "user-1");
        Set<ResourceIdDomainValueObj> result = repository.findResourceIdsByUserId(userId);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        verify(resourceCache).put(eq("user-1"), any(String.class));
    }

    @Test
    void existsActiveSession_delegates() {
        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj("sess-1");
        when(delegate.existsActiveSession(sessionId)).thenReturn(true);

        TestIo.input("sessionId", "sess-1");
        boolean result = repository.existsActiveSession(sessionId);

        TestIo.output("exists", result);
        assertTrue(result);
    }

    @Test
    void existsActiveSession_false() {
        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj("sess-1");
        when(delegate.existsActiveSession(sessionId)).thenReturn(false);

        TestIo.input("sessionId", "sess-1");
        boolean result = repository.existsActiveSession(sessionId);

        TestIo.output("exists", result);
        assertFalse(result);
    }

    @Test
    void evictUser_evictsAllThreeCaches() {
        TestIo.input("userId", "user-1");
        repository.evictUser("user-1");

        TestIo.output("evicted", true);
        verify(roleCache).evict("user-1");
        verify(permissionCache).evict("user-1");
        verify(resourceCache).evict("user-1");
    }

    @Test
    void evictAll_clearsAllThreeCaches() {
        TestIo.input("invoked", true);
        repository.evictAll();

        TestIo.output("cleared", true);
        verify(roleCache).clear();
        verify(permissionCache).clear();
        verify(resourceCache).clear();
    }

    @Test
    void cacheManager_getCache_returnsCacheInstances() {
        TestIo.input("cacheCount", 3);
        Cache r = cacheManager.getCache(AuthCacheNamesAppModel.ROLE_IDS);
        Cache p = cacheManager.getCache(AuthCacheNamesAppModel.PERMISSION_IDS);
        Cache c = cacheManager.getCache(AuthCacheNamesAppModel.RESOURCE_IDS);

        TestIo.output("roleCache", r != null);
        TestIo.output("permissionCache", p != null);
        TestIo.output("resourceCache", c != null);
        assertNotNull(r);
        assertNotNull(p);
        assertNotNull(c);
    }

    private static <T> void assertNotNull(T value) {
        org.junit.jupiter.api.Assertions.assertNotNull(value);
    }
}
