package com.drizzlepal.domains.auth.application.authorization;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppServiceImpl;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthorizationServiceImplTest {

    private static final String USER_ID = "user-1";

    private static final String RESOURCE_ID = "api.admin.tags.page";

    private AuthQueryRepository authQueryRepository;

    private DataPermissionPolicyRepository dataPermissionPolicyRepository;

    private AuthorizationAppServiceImpl service;

    @BeforeEach
    void setUp() {
        authQueryRepository = mock(AuthQueryRepository.class);
        dataPermissionPolicyRepository = mock(DataPermissionPolicyRepository.class);
        service = new AuthorizationAppServiceImpl(authQueryRepository, dataPermissionPolicyRepository);
        when(authQueryRepository.findRoleIdsByUserId(new UserId(USER_ID))).thenReturn(Set.of(new RoleId("role-1")));
    }

    @Test
    void resolveResourceAccess_shouldReturnNotGrantedWhenResourceMissing() {
        when(authQueryRepository.findResourceIdsByUserId(new UserId(USER_ID)))
                .thenReturn(Set.of(new ResourceId("api.admin.others.page")));

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("granted", result.isGranted());
        assertFalse(result.isGranted());
        assertNull(result.getDataScope());
    }

    @Test
    void resolveResourceAccess_shouldReturnAllScopeWhenAllPolicyConfigured() {
        when(authQueryRepository.findResourceIdsByUserId(new UserId(USER_ID)))
                .thenReturn(Set.of(new ResourceId(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(), new ResourceId(RESOURCE_ID)))
                .thenReturn(List.of(policy("policy-1", DataScopeType.ALL, List.of())));

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("granted", result.isGranted());
        TestIo.output("selfOnly", result.getDataScope().isSelfOnly());
        assertTrue(result.isGranted());
        assertFalse(result.getDataScope().isSelfOnly());
        assertTrue(result.getDataScope().getCategoryWhitelist().isEmpty());
    }

    @Test
    void resolveResourceAccess_shouldReturnSelfScopeWhenSelfPolicyConfigured() {
        when(authQueryRepository.findResourceIdsByUserId(new UserId(USER_ID)))
                .thenReturn(Set.of(new ResourceId(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(), new ResourceId(RESOURCE_ID)))
                .thenReturn(List.of(policy("policy-1", DataScopeType.SELF, List.of())));

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("granted", result.isGranted());
        TestIo.output("selfOnly", result.getDataScope().isSelfOnly());
        assertTrue(result.isGranted());
        assertTrue(result.getDataScope().isSelfOnly());
    }

    @Test
    void resolveResourceAccess_shouldAggregateCategoryWhitelist() {
        when(authQueryRepository.findResourceIdsByUserId(new UserId(USER_ID)))
                .thenReturn(Set.of(new ResourceId(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(), new ResourceId(RESOURCE_ID)))
                .thenReturn(List.of(policy("policy-1", DataScopeType.TAG_CATEGORY_ID_WHITELIST, List.of("c1", "c2"))));

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("scopeValues", "c1,c2");
        TestIo.output("categoryWhitelist", result.getDataScope().getCategoryWhitelist());
        assertTrue(result.isGranted());
        assertEquals(Set.of("c1", "c2"), result.getDataScope().getCategoryWhitelist());
    }

    @Test
    void resolveResourceAccess_shouldAggregateTagBlacklist() {
        when(authQueryRepository.findResourceIdsByUserId(new UserId(USER_ID)))
                .thenReturn(Set.of(new ResourceId(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(), new ResourceId(RESOURCE_ID)))
                .thenReturn(List.of(policy("policy-1", DataScopeType.TAG_ID_BLACKLIST, List.of("t1"))));

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("scopeValues", "t1");
        TestIo.output("tagBlacklist", result.getDataScope().getTagBlacklist());
        assertTrue(result.isGranted());
        assertEquals(Set.of("t1"), result.getDataScope().getTagBlacklist());
    }

    @Test
    void resolveResourceAccess_shouldMergeAllFourStrategiesFromMultiplePolicies() {
        when(authQueryRepository.findResourceIdsByUserId(new UserId(USER_ID)))
                .thenReturn(Set.of(new ResourceId(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(), new ResourceId(RESOURCE_ID)))
                .thenReturn(List.of(policy("p1", DataScopeType.TAG_CATEGORY_ID_WHITELIST, List.of("c1")),
                        policy("p2", DataScopeType.TAG_CATEGORY_ID_BLACKLIST, List.of("c2")),
                        policy("p3", DataScopeType.TAG_ID_WHITELIST, List.of("t1")),
                        policy("p4", DataScopeType.TAG_ID_BLACKLIST, List.of("t2"))));

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("policies", "whitelist+blacklist");
        TestIo.output("categoryWhitelist", result.getDataScope().getCategoryWhitelist());
        TestIo.output("tagWhitelist", result.getDataScope().getTagWhitelist());
        assertTrue(result.isGranted());
        assertEquals(Set.of("c1"), result.getDataScope().getCategoryWhitelist());
        assertEquals(Set.of("c2"), result.getDataScope().getCategoryBlacklist());
        assertEquals(Set.of("t1"), result.getDataScope().getTagWhitelist());
        assertEquals(Set.of("t2"), result.getDataScope().getTagBlacklist());
    }

    @Test
    void resolveResourceAccess_shouldReturnNullScopeWhenGrantedButNoPolicy() {
        when(authQueryRepository.findResourceIdsByUserId(new UserId(USER_ID)))
                .thenReturn(Set.of(new ResourceId(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(), new ResourceId(RESOURCE_ID)))
                .thenReturn(List.of());

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("granted", result.isGranted());
        assertTrue(result.isGranted());
        assertNull(result.getDataScope());
    }

    private DataPermissionPolicy policy(String id, DataScopeType scopeType, List<String> scopeValues) {
        return new DataPermissionPolicy(new DataPermissionPolicyId(id), new RoleId("role-1"),
                new ResourceId(RESOURCE_ID), scopeType, scopeValues);
    }

    private Set<RoleId> anyRoleIds() {
        return Set.of(new RoleId("role-1"));
    }

}
