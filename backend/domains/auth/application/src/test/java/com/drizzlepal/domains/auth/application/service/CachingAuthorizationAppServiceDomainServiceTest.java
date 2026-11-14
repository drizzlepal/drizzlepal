package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.auth.application.model.CachedAccessAppModel;
import com.drizzlepal.domains.auth.application.port.CacheableAppPort;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScopeDomainValueObj;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CachingAuthorizationAppServiceDomainServiceTest {

    private CachedAccessAppModel model(Boolean granted, String dataScopeType, String selfOnly) {
        return new CachedAccessAppModel(granted, dataScopeType, selfOnly, null, null, null, null, null, null, null,
                null, null, null);
    }

    private DataAccessScopeDomainValueObj scope(boolean selfOnly) {
        return new DataAccessScopeDomainValueObj(selfOnly, Set.of("cat-w"), Set.of("cat-b"), Set.of("tag-w"),
                Set.of("tag-b"), Set.of("org-w"), Set.of("org-b"), Set.of("owner-w"), Set.of("owner-b"),
                Set.of("type-w"), Set.of("type-b"));
    }

    @Test
    void shouldCacheResourceGrantDecision() {
        AuthorizationAppService delegate = mock(AuthorizationAppService.class);
        CacheableAppPort cache = mock(CacheableAppPort.class);
        CachingAuthorizationAppService service = new CachingAuthorizationAppService(delegate, cache);
        when(cache.get("u1:r1", CachedAccessAppModel.class)).thenReturn(Optional.empty());
        when(delegate.isResourceGranted("u1", "r1")).thenReturn(true);
        TestIo.input("resourceId", "r1");
        TestIo.output("granted", service.isResourceGranted("u1", "r1"));
        assertTrue(service.isResourceGranted("u1", "r1"));
        verify(cache, atLeastOnce()).put(eq("u1:r1"), any(CachedAccessAppModel.class));

        when(cache.get("u2:r1", CachedAccessAppModel.class)).thenReturn(Optional.of(model(false, null, null)));
        assertFalse(service.isResourceGranted("u2", "r1"));
        verify(delegate, never()).isResourceGranted("u2", "r1");
    }

    @Test
    void shouldEnsureResourceGrantedOrThrow() {
        AuthorizationAppService delegate = mock(AuthorizationAppService.class);
        CacheableAppPort cache = mock(CacheableAppPort.class);
        CachingAuthorizationAppService service = new CachingAuthorizationAppService(delegate, cache);
        when(cache.get("u1:r1", CachedAccessAppModel.class)).thenReturn(Optional.of(model(true, null, null)));
        TestIo.input("resourceId", "r1");
        TestIo.output("granted", true);
        assertDoesNotThrow(() -> service.ensureResourceGranted("u1", "r1"));
        when(cache.get("u1:r2", CachedAccessAppModel.class)).thenReturn(Optional.of(model(false, null, null)));
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.ensureResourceGranted("u1", "r2"));
    }

    @Test
    void shouldResolveDataScopeWithCacheAndDeniedMarker() {
        AuthorizationAppService delegate = mock(AuthorizationAppService.class);
        CacheableAppPort cache = mock(CacheableAppPort.class);
        CachingAuthorizationAppService service = new CachingAuthorizationAppService(delegate, cache);
        when(cache.get("u1:r1", CachedAccessAppModel.class))
                .thenReturn(Optional.of(model(null, DataScopeTypeDomainEnum.ALL.name(), null)));
        TestIo.input("resourceId", "r1");
        TestIo.output("scope", service.resolveDataScope("u1", "r1"));
        assertEquals(DataScopeTypeDomainEnum.ALL, service.resolveDataScope("u1", "r1"));

        when(cache.get("u1:r2", CachedAccessAppModel.class)).thenReturn(Optional.of(model(null, "DENIED", null)));
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.resolveDataScope("u1", "r2"));

        when(cache.get("u2:r1", CachedAccessAppModel.class)).thenReturn(Optional.empty());
        when(delegate.resolveDataScope("u2", "r1")).thenReturn(DataScopeTypeDomainEnum.SELF);
        assertEquals(DataScopeTypeDomainEnum.SELF, service.resolveDataScope("u2", "r1"));

        when(cache.get("u3:r1", CachedAccessAppModel.class)).thenReturn(Optional.empty());
        when(delegate.resolveDataScope("u3", "r1")).thenThrow(new AccessDeniedException("no policy"));
        assertThrows(AccessDeniedException.class, () -> service.resolveDataScope("u3", "r1"));
    }

    @Test
    void shouldEnsureUserScope() {
        AuthorizationAppService delegate = mock(AuthorizationAppService.class);
        CacheableAppPort cache = mock(CacheableAppPort.class);
        CachingAuthorizationAppService service = new CachingAuthorizationAppService(delegate, cache);
        when(cache.get("op:r1", CachedAccessAppModel.class)).thenReturn(Optional.of(model(true, null, null)));
        when(cache.get("op:r2", CachedAccessAppModel.class))
                .thenReturn(Optional.of(new CachedAccessAppModel(true, DataScopeTypeDomainEnum.SELF.name(), null, null,
                        null, null, null, null, null, null, null, null, null)));
        TestIo.input("target", "target-1");
        TestIo.output("ok", true);
        assertDoesNotThrow(() -> service.ensureUserScope("op", "op", "r2"));
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.ensureUserScope("op", "other", "r2"));
    }

    @Test
    void shouldResolveDataScopeFilter() {
        AuthorizationAppService delegate = mock(AuthorizationAppService.class);
        CacheableAppPort cache = mock(CacheableAppPort.class);
        CachingAuthorizationAppService service = new CachingAuthorizationAppService(delegate, cache);
        when(cache.get("u1:r1", CachedAccessAppModel.class)).thenReturn(Optional.empty());
        when(delegate.resolveResourceAccess("u1", "r1"))
                .thenReturn(new com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto(false, null));
        TestIo.input("resourceId", "r1");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.resolveDataScopeFilter("u1", "r1"));

        when(cache.get("u2:r1", CachedAccessAppModel.class)).thenReturn(Optional.empty());
        when(delegate.resolveResourceAccess("u2", "r1"))
                .thenReturn(new com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto(true, null));
        assertTrue(service.resolveDataScopeFilter("u2", "r1").isSelfOnly() == false);

        when(cache.get("u3:r1", CachedAccessAppModel.class)).thenReturn(Optional.empty());
        when(delegate.resolveResourceAccess("u3", "r1"))
                .thenReturn(new com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto(true, scope(true)));
        assertTrue(service.resolveDataScopeFilter("u3", "r1").isSelfOnly());
    }

    @Test
    void shouldResolveResourceAccessThroughCache() {
        AuthorizationAppService delegate = mock(AuthorizationAppService.class);
        CacheableAppPort cache = mock(CacheableAppPort.class);
        CachingAuthorizationAppService service = new CachingAuthorizationAppService(delegate, cache);
        when(cache.get("u1:r1", CachedAccessAppModel.class)).thenReturn(Optional.of(model(false, null, null)));
        TestIo.input("resourceId", "r1");
        TestIo.output("granted", service.resolveResourceAccess("u1", "r1").isGranted());
        assertFalse(service.resolveResourceAccess("u1", "r1").isGranted());

        when(cache.get("u2:r1", CachedAccessAppModel.class)).thenReturn(Optional.of(model(true, null, null)));
        assertTrue(service.resolveResourceAccess("u2", "r1").isGranted());
        assertNull(service.resolveResourceAccess("u2", "r1").getDataScope());

        when(cache.get("u3:r1", CachedAccessAppModel.class))
                .thenReturn(Optional.of(new CachedAccessAppModel(true, null, "true", Set.of("cw"), Set.of("cb"),
                        Set.of("tw"), Set.of("tb"), Set.of("ow"), Set.of("ob"), Set.of("ownerw"), Set.of("ownerb"),
                        Set.of("typew"), Set.of("typeb"))));
        var withScope = service.resolveResourceAccess("u3", "r1");
        assertTrue(withScope.isGranted());
        assertTrue(withScope.getDataScope().isSelfOnly());
        assertEquals(Set.of("cw"), withScope.getDataScope().getCategoryWhitelist());

        when(cache.get("u4:r1", CachedAccessAppModel.class)).thenReturn(Optional.empty());
        when(delegate.resolveResourceAccess("u4", "r1"))
                .thenReturn(new com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto(false, null));
        assertFalse(service.resolveResourceAccess("u4", "r1").isGranted());

        when(cache.get("u5:r1", CachedAccessAppModel.class)).thenReturn(Optional.empty());
        when(delegate.resolveResourceAccess("u5", "r1"))
                .thenReturn(new com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto(true, scope(false)));
        assertTrue(service.resolveResourceAccess("u5", "r1").isGranted());
        verify(cache, atLeastOnce()).put(anyString(), any(CachedAccessAppModel.class));
    }

    @Test
    void shouldFillEmptySetsWhenCachedModelHasNullCollections() {
        AuthorizationAppService delegate = mock(AuthorizationAppService.class);
        CacheableAppPort cache = mock(CacheableAppPort.class);
        CachingAuthorizationAppService service = new CachingAuthorizationAppService(delegate, cache);
        when(cache.get("u6:r1", CachedAccessAppModel.class)).thenReturn(Optional.of(new CachedAccessAppModel(true,
                null, "false", null, null, null, null, null, null, null, null, null, null)));
        TestIo.input("resourceId", "r1");
        var result = service.resolveResourceAccess("u6", "r1");
        TestIo.output("categoryWhitelist", result.getDataScope().getCategoryWhitelist());
        assertTrue(result.isGranted());
        assertFalse(result.getDataScope().isSelfOnly());
        assertEquals(Set.of(), result.getDataScope().getCategoryWhitelist());
        assertEquals(Set.of(), result.getDataScope().getResourceTypeBlacklist());
    }

}
