package com.drizzlepal.domains.auth.application.authorization;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppServiceImpl;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthorizationServiceImplTest {

    private static final String USER_ID = "user-1";

    private static final String RESOURCE_ID = "api.admin.tags.page";

    private AuthQueryRepositoryDomainRepository authQueryRepository;

    private DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository;

    private DomainLogger domainLogger;

    private AuthorizationAppServiceImpl service;

    @BeforeEach
    void setUp() {
        authQueryRepository = mock(AuthQueryRepositoryDomainRepository.class);
        dataPermissionPolicyRepository = mock(DataPermissionPolicyRepositoryDomainRepository.class);
        domainLogger = mock(DomainLogger.class);
        service = new AuthorizationAppServiceImpl(authQueryRepository, dataPermissionPolicyRepository, domainLogger);
        when(authQueryRepository.findRoleIdsByUserId(new UserIdDomainValueObj(USER_ID)))
                .thenReturn(Set.of(new RoleIdDomainValueObj("role-1")));
    }

    @Test
    void resolveResourceAccess_shouldReturnNotGrantedWhenResourceMissing() {
        when(authQueryRepository.findResourceIdsByUserId(new UserIdDomainValueObj(USER_ID)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj("api.admin.others.page")));

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("granted", result.isGranted());
        assertFalse(result.isGranted());
        assertNull(result.getDataScope());
    }

    @Test
    void resolveResourceAccess_shouldReturnAllScopeWhenAllPolicyConfigured() {
        when(authQueryRepository.findResourceIdsByUserId(new UserIdDomainValueObj(USER_ID)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(),
                new ResourceIdDomainValueObj(RESOURCE_ID)))
                .thenReturn(List.of(policy("policy-1", DataScopeTypeDomainEnum.ALL, List.of())));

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
        when(authQueryRepository.findResourceIdsByUserId(new UserIdDomainValueObj(USER_ID)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(),
                new ResourceIdDomainValueObj(RESOURCE_ID)))
                .thenReturn(List.of(policy("policy-1", DataScopeTypeDomainEnum.SELF, List.of())));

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
        when(authQueryRepository.findResourceIdsByUserId(new UserIdDomainValueObj(USER_ID)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(),
                new ResourceIdDomainValueObj(RESOURCE_ID)))
                .thenReturn(List.of(
                        policy("policy-1", DataScopeTypeDomainEnum.TAG_CATEGORY_ID_WHITELIST, List.of("c1", "c2"))));

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("scopeValues", "c1,c2");
        TestIo.output("categoryWhitelist", result.getDataScope().getCategoryWhitelist());
        assertTrue(result.isGranted());
        assertEquals(Set.of("c1", "c2"), result.getDataScope().getCategoryWhitelist());
    }

    @Test
    void resolveResourceAccess_shouldAggregateTagBlacklist() {
        when(authQueryRepository.findResourceIdsByUserId(new UserIdDomainValueObj(USER_ID)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(),
                new ResourceIdDomainValueObj(RESOURCE_ID)))
                .thenReturn(List.of(policy("policy-1", DataScopeTypeDomainEnum.TAG_ID_BLACKLIST, List.of("t1"))));

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("scopeValues", "t1");
        TestIo.output("tagBlacklist", result.getDataScope().getTagBlacklist());
        assertTrue(result.isGranted());
        assertEquals(Set.of("t1"), result.getDataScope().getTagBlacklist());
    }

    @Test
    void resolveResourceAccess_shouldMergeAllFourStrategiesFromMultiplePolicies() {
        when(authQueryRepository.findResourceIdsByUserId(new UserIdDomainValueObj(USER_ID)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(),
                new ResourceIdDomainValueObj(RESOURCE_ID)))
                .thenReturn(List.of(policy("p1", DataScopeTypeDomainEnum.TAG_CATEGORY_ID_WHITELIST, List.of("c1")),
                        policy("p2", DataScopeTypeDomainEnum.TAG_CATEGORY_ID_BLACKLIST, List.of("c2")),
                        policy("p3", DataScopeTypeDomainEnum.TAG_ID_WHITELIST, List.of("t1")),
                        policy("p4", DataScopeTypeDomainEnum.TAG_ID_BLACKLIST, List.of("t2"))));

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
        when(authQueryRepository.findResourceIdsByUserId(new UserIdDomainValueObj(USER_ID)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj(RESOURCE_ID)));
        when(dataPermissionPolicyRepository.findByRoleIdsAndResourceId(anyRoleIds(),
                new ResourceIdDomainValueObj(RESOURCE_ID))).thenReturn(List.of());

        ResourceAccessAppDto result = service.resolveResourceAccess(USER_ID, RESOURCE_ID);

        TestIo.input("userId", USER_ID);
        TestIo.input("resourceId", RESOURCE_ID);
        TestIo.output("granted", result.isGranted());
        assertTrue(result.isGranted());
        assertNull(result.getDataScope());
    }

    private DataPermissionPolicyDomainAggregate policy(String id, DataScopeTypeDomainEnum scopeType,
            List<String> scopeValues) {
        return new DataPermissionPolicyDomainAggregate(new DataPermissionPolicyIdDomainValueObj(id),
                new RoleIdDomainValueObj("role-1"), new ResourceIdDomainValueObj(RESOURCE_ID), scopeType, scopeValues);
    }

    private Set<RoleIdDomainValueObj> anyRoleIds() {
        return Set.of(new RoleIdDomainValueObj("role-1"));
    }

}
