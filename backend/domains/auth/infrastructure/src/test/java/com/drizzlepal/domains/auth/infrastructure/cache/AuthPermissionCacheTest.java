package com.drizzlepal.domains.auth.infrastructure.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.cache.local.LocalCacheConfig;
import com.drizzlepal.commons.cache.local.LocalCacheManager;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationServiceImpl;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepository;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/** 权限读路径缓存行为测试（本地缓存管理器 + 假委托）。 */
class AuthPermissionCacheTest {

    private final AtomicInteger roleQueryCount = new AtomicInteger();

    private final AtomicInteger grantQueryCount = new AtomicInteger();

    private final AtomicInteger policyQueryCount = new AtomicInteger();

    private class FakeAuthQueryRepository implements AuthQueryRepository {

        @Override
        public Set<RoleId> findRoleIdsByUserId(UserId userId) {
            roleQueryCount.incrementAndGet();
            return Set.of(new RoleId("role-1"));
        }

        @Override
        public Set<PermissionId> findPermissionIdsByUserId(UserId userId) {
            return Set.of(new PermissionId("perm-1"));
        }

        @Override
        public Set<ResourceId> findResourceIdsByUserId(UserId userId) {
            grantQueryCount.incrementAndGet();
            return Set.of(new ResourceId("api.admin.roles.page"));
        }

        @Override
        public boolean existsActiveSession(SessionId sessionId) {
            return true;
        }

    }

    private class EmptyPolicyRepository
            implements com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository {

        @Override
        public DataPermissionPolicy save(DataPermissionPolicy policy) {
            return policy;
        }

        @Override
        public List<DataPermissionPolicy> saveAll(List<DataPermissionPolicy> policies) {
            return policies;
        }

        @Override
        public Optional<DataPermissionPolicy> findById(DataPermissionPolicyId policyId) {
            return Optional.empty();
        }

        @Override
        public List<DataPermissionPolicy> findByRoleIdsAndResourceId(Set<RoleId> roleIds, ResourceId resourceId) {
            policyQueryCount.incrementAndGet();
            return List.of();
        }

        @Override
        public List<DataPermissionPolicy> findByScopeTypeAndValue(String scopeType, String scopeValue) {
            return List.of();
        }

        @Override
        public void deleteById(DataPermissionPolicyId policyId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public PageResult<DataPermissionPolicy> findPage(int page, int size, String roleId, String resourceId) {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'findPage'");
        }

    }

    @Test
    void cachingAuthQueryRepositoryShouldHitCacheUntilEvicted() {
        LocalCacheManager cacheManager = new LocalCacheManager(LocalCacheConfig.ofDefault("t"), null);
        CachingAuthQueryRepository repository = new CachingAuthQueryRepository(new FakeAuthQueryRepository(),
                cacheManager);
        UserId userId = new UserId("u1");

        repository.findRoleIdsByUserId(userId);
        repository.findRoleIdsByUserId(userId);
        TestIo.input("roleQueryCountAfterTwice", roleQueryCount.get());
        assertEquals(1, roleQueryCount.get());

        repository.findRoleIdsByUserId(new UserId("u2"));
        assertEquals(2, roleQueryCount.get());

        repository.evictUser("u1");
        repository.findRoleIdsByUserId(userId);
        TestIo.output("roleQueryCountAfterEvict", roleQueryCount.get());
        assertEquals(3, roleQueryCount.get());

        repository.evictAll();
        repository.findRoleIdsByUserId(userId);
        assertEquals(4, roleQueryCount.get());
    }

    @Test
    void cachingAuthorizationServiceShouldCacheGrantSnapshots() {
        LocalCacheManager cacheManager = new LocalCacheManager(LocalCacheConfig.ofDefault("t"), null);
        CachingAuthorizationService service = new CachingAuthorizationService(
                new AuthorizationServiceImpl(new FakeAuthQueryRepository(), new EmptyPolicyRepository()), cacheManager);

        assertTrue(service.isResourceGranted("u1", "api.admin.roles.page"));
        assertTrue(service.isResourceGranted("u1", "api.admin.roles.page"));
        TestIo.output("grantQueryCount", grantQueryCount.get());
        assertEquals(1, grantQueryCount.get());

        var result = service.resolveResourceAccess("u1", "api.admin.roles.page");
        TestIo.output("accessGranted", result.isGranted());
        assertTrue(result.isGranted());
        assertEquals(1, grantQueryCount.get());
    }

    @Test
    void cachingAuthorizationServiceShouldCacheDeniedDataScope() {
        LocalCacheManager cacheManager = new LocalCacheManager(LocalCacheConfig.ofDefault("t"), null);
        CachingAuthorizationService service = new CachingAuthorizationService(
                new AuthorizationServiceImpl(new FakeAuthQueryRepository(), new EmptyPolicyRepository()), cacheManager);

        assertThrows(AccessDeniedException.class, () -> service.resolveDataScope("u1", "res-1"));
        assertEquals(1, policyQueryCount.get());
        assertThrows(AccessDeniedException.class, () -> service.resolveDataScope("u1", "res-1"));
        TestIo.output("policyQueryCountAfterDeniedCache", policyQueryCount.get());
        assertEquals(1, policyQueryCount.get());
    }

}
