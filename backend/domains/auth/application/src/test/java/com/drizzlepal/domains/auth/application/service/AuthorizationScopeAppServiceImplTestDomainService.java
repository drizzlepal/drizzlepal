package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.application.dto.DataScopeFilterAppDto;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthorizationScopeAppServiceImplTestDomainService {

    private static final String USER = "user-1";
    private static final String RES = "api.admin.tags.page";

    private AuthorizationAppServiceImpl service(AuthQueryRepositoryDomainRepository authQuery,
            DataPermissionPolicyRepositoryDomainRepository policyRepo) {
        return new AuthorizationAppServiceImpl(authQuery, policyRepo, mock(DomainLogger.class));
    }

    private DataPermissionPolicyDomainAggregate policy(String id, DataScopeTypeDomainEnum type, List<String> values) {
        return new DataPermissionPolicyDomainAggregate(new DataPermissionPolicyIdDomainValueObj(id),
                new RoleIdDomainValueObj("role-1"), new ResourceIdDomainValueObj(RES), type, values);
    }

    @Test
    void shouldCheckResourceGrant() {
        AuthQueryRepositoryDomainRepository authQuery = mock(AuthQueryRepositoryDomainRepository.class);
        DataPermissionPolicyRepositoryDomainRepository policyRepo = mock(DataPermissionPolicyRepositoryDomainRepository.class);
        AuthorizationAppServiceImpl service = service(authQuery, policyRepo);
        when(authQuery.findResourceIdsByUserId(new UserIdDomainValueObj(USER)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj(RES)));
        TestIo.input("resourceId", RES);
        TestIo.output("granted", service.isResourceGranted(USER, RES));
        assertTrue(service.isResourceGranted(USER, RES));
        assertDoesNotThrow(() -> service.ensureResourceGranted(USER, RES));
        when(authQuery.findResourceIdsByUserId(new UserIdDomainValueObj("user-2"))).thenReturn(Set.of());
        assertFalse(service.isResourceGranted("user-2", RES));
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.ensureResourceGranted("user-2", RES));
    }

    @Test
    void shouldResolveDataScopeType() {
        AuthQueryRepositoryDomainRepository authQuery = mock(AuthQueryRepositoryDomainRepository.class);
        DataPermissionPolicyRepositoryDomainRepository policyRepo = mock(DataPermissionPolicyRepositoryDomainRepository.class);
        AuthorizationAppServiceImpl service = service(authQuery, policyRepo);
        when(authQuery.findRoleIdsByUserId(new UserIdDomainValueObj(USER)))
                .thenReturn(Set.of(new RoleIdDomainValueObj("role-1")));
        when(policyRepo.findByRoleIdsAndResourceId(anySet(), any()))
                .thenReturn(List.of(policy("p1", DataScopeTypeDomainEnum.ALL, List.of())));
        TestIo.input("resourceId", RES);
        TestIo.output("scope", service.resolveDataScope(USER, RES));
        assertEquals(DataScopeTypeDomainEnum.ALL, service.resolveDataScope(USER, RES));

        when(policyRepo.findByRoleIdsAndResourceId(anySet(), any()))
                .thenReturn(List.of(policy("p2", DataScopeTypeDomainEnum.SELF, List.of())));
        assertEquals(DataScopeTypeDomainEnum.SELF, service.resolveDataScope(USER, RES));

        when(policyRepo.findByRoleIdsAndResourceId(anySet(), any()))
                .thenReturn(List.of(policy("p3", DataScopeTypeDomainEnum.TAG_ID_WHITELIST, List.of("t1"))));
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.resolveDataScope(USER, RES));

        when(authQuery.findRoleIdsByUserId(new UserIdDomainValueObj("user-3"))).thenReturn(Set.of());
        assertThrows(AccessDeniedException.class, () -> service.resolveDataScope("user-3", RES));
    }

    @Test
    void shouldResolveDataScopeFilter() {
        AuthQueryRepositoryDomainRepository authQuery = mock(AuthQueryRepositoryDomainRepository.class);
        DataPermissionPolicyRepositoryDomainRepository policyRepo = mock(DataPermissionPolicyRepositoryDomainRepository.class);
        AuthorizationAppServiceImpl service = service(authQuery, policyRepo);
        when(authQuery.findRoleIdsByUserId(new UserIdDomainValueObj(USER)))
                .thenReturn(Set.of(new RoleIdDomainValueObj("role-1")));
        when(policyRepo.findByRoleIdsAndResourceId(anySet(), any())).thenReturn(List.of());
        TestIo.input("resourceId", RES);
        TestIo.output("allowAll", service.resolveDataScopeFilter(USER, RES).isSelfOnly());
        assertFalse(service.resolveDataScopeFilter(USER, RES).isSelfOnly());

        when(policyRepo.findByRoleIdsAndResourceId(anySet(), any()))
                .thenReturn(List.of(policy("p1", DataScopeTypeDomainEnum.SELF, List.of())));
        assertTrue(service.resolveDataScopeFilter(USER, RES).isSelfOnly());

        when(authQuery.findRoleIdsByUserId(new UserIdDomainValueObj("user-3"))).thenReturn(Set.of());
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.resolveDataScopeFilter("user-3", RES));
    }

    @Test
    void shouldEnsureUserScope() {
        AuthQueryRepositoryDomainRepository authQuery = mock(AuthQueryRepositoryDomainRepository.class);
        DataPermissionPolicyRepositoryDomainRepository policyRepo = mock(DataPermissionPolicyRepositoryDomainRepository.class);
        AuthorizationAppServiceImpl service = service(authQuery, policyRepo);
        when(authQuery.findResourceIdsByUserId(new UserIdDomainValueObj(USER)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj(RES)));
        when(authQuery.findRoleIdsByUserId(new UserIdDomainValueObj(USER)))
                .thenReturn(Set.of(new RoleIdDomainValueObj("role-1")));
        when(policyRepo.findByRoleIdsAndResourceId(anySet(), any()))
                .thenReturn(List.of(policy("p1", DataScopeTypeDomainEnum.SELF, List.of())));
        TestIo.input("target", USER);
        TestIo.output("same", true);
        assertDoesNotThrow(() -> service.ensureUserScope(USER, USER, RES));
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.ensureUserScope(USER, "other", RES));

        when(policyRepo.findByRoleIdsAndResourceId(anySet(), any()))
                .thenReturn(List.of(policy("p2", DataScopeTypeDomainEnum.ALL, List.of())));
        assertDoesNotThrow(() -> service.ensureUserScope(USER, "other", RES));
    }

    @Test
    void shouldNormalizeAllRemainingScopeDimensions() {
        AuthQueryRepositoryDomainRepository authQuery = mock(AuthQueryRepositoryDomainRepository.class);
        DataPermissionPolicyRepositoryDomainRepository policyRepo = mock(DataPermissionPolicyRepositoryDomainRepository.class);
        AuthorizationAppServiceImpl service = service(authQuery, policyRepo);
        when(authQuery.findResourceIdsByUserId(new UserIdDomainValueObj(USER)))
                .thenReturn(Set.of(new ResourceIdDomainValueObj(RES)));
        when(authQuery.findRoleIdsByUserId(new UserIdDomainValueObj(USER)))
                .thenReturn(Set.of(new RoleIdDomainValueObj("role-1")));
        when(policyRepo.findByRoleIdsAndResourceId(anySet(), any())).thenReturn(List.of(
                policy("p1", DataScopeTypeDomainEnum.ORGANIZATION_ID_WHITELIST, List.of("org-w")),
                policy("p2", DataScopeTypeDomainEnum.ORGANIZATION_ID_BLACKLIST, List.of("org-b")),
                policy("p3", DataScopeTypeDomainEnum.OWNER_ID_WHITELIST, List.of("owner-w")),
                policy("p4", DataScopeTypeDomainEnum.OWNER_ID_BLACKLIST, List.of("owner-b")),
                policy("p5", DataScopeTypeDomainEnum.RESOURCE_TYPE_WHITELIST, List.of("type-w")),
                policy("p6", DataScopeTypeDomainEnum.RESOURCE_TYPE_BLACKLIST, List.of("type-b"))));
        var scope = service.resolveResourceAccess(USER, RES).getDataScope();
        TestIo.input("dimensions", "org/owner/type");
        TestIo.output("orgWhitelist", scope.getOrganizationWhitelist());
        assertNotNull(scope);
        assertEquals(Set.of("org-w"), scope.getOrganizationWhitelist());
        assertEquals(Set.of("org-b"), scope.getOrganizationBlacklist());
        assertEquals(Set.of("owner-w"), scope.getOwnerWhitelist());
        assertEquals(Set.of("owner-b"), scope.getOwnerBlacklist());
        assertEquals(Set.of("type-w"), scope.getResourceTypeWhitelist());
        assertEquals(Set.of("type-b"), scope.getResourceTypeBlacklist());
    }

}
