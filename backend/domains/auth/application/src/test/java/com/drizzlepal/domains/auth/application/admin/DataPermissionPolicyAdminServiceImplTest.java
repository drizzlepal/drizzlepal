package com.drizzlepal.domains.auth.application.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.DataPermissionPolicyAppServiceImpl;
import com.drizzlepal.domains.auth.application.dto.CreateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.domain.exception.InvalidDataScopeExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

class DataPermissionPolicyAdminServiceImplTest {

    private DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository;

    private AuthorizationAppService authorizationService;

    private DataPermissionPolicyAppServiceImpl service;

    @BeforeEach
    void setUp() {
        dataPermissionPolicyRepository = mock(DataPermissionPolicyRepositoryDomainRepository.class);
        authorizationService = mock(AuthorizationAppService.class);
        service = new DataPermissionPolicyAppServiceImpl(dataPermissionPolicyRepository, authorizationService,
                mock(PermissionCachePortDomainPort.class), mock(DomainLogger.class));
    }

    @Test
    void createRejectsMissingScopeValuesForWhitelist() {
        CreateDataPermissionPolicyAppDto command = new CreateDataPermissionPolicyAppDto("policy-1", "role-1",
                "api.admin.tags.page", "TAG_ID_WHITELIST", List.of());

        TestIo.input("scopeType", command.getScopeType());
        TestIo.output("exception", InvalidDataScopeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidDataScopeExceptionDomainException.class, () -> service.create(command, "admin-1"));
    }

    @Test
    void createRejectsScopeValuesForAll() {
        CreateDataPermissionPolicyAppDto command = new CreateDataPermissionPolicyAppDto("policy-1", "role-1",
                "api.admin.tags.page", "ALL", List.of("tag-1"));

        TestIo.input("scopeType", command.getScopeType());
        TestIo.output("exception", InvalidDataScopeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidDataScopeExceptionDomainException.class, () -> service.create(command, "admin-1"));
    }

    @Test
    void createSavesPolicyAndReturnsResult() {
        CreateDataPermissionPolicyAppDto command = new CreateDataPermissionPolicyAppDto("policy-1", "role-1",
                "api.admin.tags.page", "TAG_ID_WHITELIST", List.of("tag-1", "tag-2"));
        when(dataPermissionPolicyRepository.save(any(DataPermissionPolicyDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(command, "admin-1");

        TestIo.input("policyId", command.getId());
        TestIo.output("roleId", result.getRoleId());
        TestIo.output("resourceId", result.getResourceId());
        TestIo.output("scopeType", result.getScopeType());
        TestIo.output("scopeValues", result.getScopeValues());
        assertEquals("policy-1", result.getId());
        assertEquals("role-1", result.getRoleId());
        assertEquals("api.admin.tags.page", result.getResourceId());
        assertEquals("TAG_ID_WHITELIST", result.getScopeType());
        assertEquals(List.of("tag-1", "tag-2"), result.getScopeValues());
        verify(dataPermissionPolicyRepository).save(any(DataPermissionPolicyDomainAggregate.class));
    }

    @Test
    void updateThrowsWhenPolicyNotFound() {
        UpdateDataPermissionPolicyAppDto command = new UpdateDataPermissionPolicyAppDto("policy-1", "role-1",
                "api.admin.tags.page", "SELF", List.of());
        when(dataPermissionPolicyRepository.findById(new DataPermissionPolicyIdDomainValueObj("policy-1")))
                .thenReturn(Optional.empty());

        TestIo.input("policyId", command.getId());
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class, () -> service.update(command, "admin-1"));
    }

    @Test
    void updateSavesPolicyAndReturnsResult() {
        UpdateDataPermissionPolicyAppDto command = new UpdateDataPermissionPolicyAppDto("policy-1", "role-1",
                "api.admin.tags.page", "TAG_CATEGORY_ID_BLACKLIST", List.of("c1"));
        DataPermissionPolicyDomainAggregate existing = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("policy-1"), new RoleIdDomainValueObj("role-1"),
                new ResourceIdDomainValueObj("api.admin.tags.page"), DataScopeTypeDomainEnum.SELF, List.of());
        when(dataPermissionPolicyRepository.findById(any(DataPermissionPolicyIdDomainValueObj.class)))
                .thenReturn(Optional.of(existing));
        when(dataPermissionPolicyRepository.save(any(DataPermissionPolicyDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(command, "admin-1");

        TestIo.input("policyId", command.getId());
        TestIo.output("scopeType", result.getScopeType());
        TestIo.output("scopeValues", result.getScopeValues());
        assertEquals("TAG_CATEGORY_ID_BLACKLIST", result.getScopeType());
        assertEquals(List.of("c1"), result.getScopeValues());
        verify(dataPermissionPolicyRepository).save(any(DataPermissionPolicyDomainAggregate.class));
    }

    @Test
    void findByIdReturnsPolicy() {
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("policy-1"), new RoleIdDomainValueObj("role-1"),
                new ResourceIdDomainValueObj("api.admin.tags.page"), DataScopeTypeDomainEnum.ALL, List.of());
        when(dataPermissionPolicyRepository.findById(any(DataPermissionPolicyIdDomainValueObj.class)))
                .thenReturn(Optional.of(policy));

        var result = service.findById("policy-1", "admin-1");

        TestIo.input("policyId", "policy-1");
        TestIo.output("scopeType", result.getScopeType());
        assertEquals("policy-1", result.getId());
        assertEquals("ALL", result.getScopeType());
    }

    @Test
    void pageDelegatesToQueryAndConverts() {
        Pageable pageable = new Pageable(1, 10);
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj("policy-1"), new RoleIdDomainValueObj("role-1"),
                new ResourceIdDomainValueObj("api.admin.tags.page"), DataScopeTypeDomainEnum.SELF, List.of());
        PageResult<DataPermissionPolicyDomainAggregate> policyPage = new PageResult<>(List.of(policy), 1L, 1, 10);
        when(dataPermissionPolicyRepository.findPage(1, 10, "role-1", "api.admin.tags.page")).thenReturn(policyPage);

        PageResult<?> resultPage = service.page(pageable, "role-1", "api.admin.tags.page", "admin-1");

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.output("total", resultPage.getTotal());
        TestIo.output("recordCount", resultPage.getRecords().size());
        assertEquals(1L, resultPage.getTotal());
        assertEquals(1, resultPage.getRecords().size());
    }

    @Test
    void deleteThrowsWhenNotGranted() {
        doThrow(new RuntimeException("denied")).when(authorizationService).ensureResourceGranted("admin-1",
                "api.admin.data-permission-policies.delete");

        TestIo.input("policyId", "policy-1");
        TestIo.output("denied", true);
        assertThrows(RuntimeException.class, () -> service.delete("policy-1", "admin-1"));
        verify(dataPermissionPolicyRepository, never()).deleteById(any(DataPermissionPolicyIdDomainValueObj.class));
    }

    @Test
    void deleteDelegatesWhenGranted() {
        service.delete("policy-1", "admin-1");

        TestIo.input("policyId", "policy-1");
        TestIo.output("deleted", true);
        verify(dataPermissionPolicyRepository).deleteById(any(DataPermissionPolicyIdDomainValueObj.class));
    }

    @Test
    void importPoliciesSavesAllInOneTransaction() {
        List<CreateDataPermissionPolicyAppDto> commands = List.of(
                new CreateDataPermissionPolicyAppDto("policy-1", "role-1", "api.admin.tags.page", "ALL", List.of()),
                new CreateDataPermissionPolicyAppDto("policy-2", "role-2", "api.admin.users.page", "SELF", List.of()));
        when(dataPermissionPolicyRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var results = service.importPolicies(
                new com.drizzlepal.domains.auth.application.dto.ImportDataPermissionPoliciesAppDto(commands),
                "admin-1");

        TestIo.input("policyCount", commands.size());
        TestIo.output("resultCount", results.size());
        assertEquals(2, results.size());
        assertEquals("policy-1", results.get(0).getId());
        assertEquals("policy-2", results.get(1).getId());
        verify(dataPermissionPolicyRepository).saveAll(any());
        verify(dataPermissionPolicyRepository, never()).save(any(DataPermissionPolicyDomainAggregate.class));
    }

    @Test
    void importPoliciesRejectsDuplicateIds() {
        List<CreateDataPermissionPolicyAppDto> commands = List.of(
                new CreateDataPermissionPolicyAppDto("policy-1", "role-1", "api.admin.tags.page", "ALL", List.of()),
                new CreateDataPermissionPolicyAppDto("policy-1", "role-2", "api.admin.users.page", "SELF", List.of()));

        TestIo.input("duplicateId", "policy-1");
        TestIo.output("exception", InvalidDataScopeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidDataScopeExceptionDomainException.class,
                () -> service.importPolicies(
                        new com.drizzlepal.domains.auth.application.dto.ImportDataPermissionPoliciesAppDto(commands),
                        "admin-1"));
        verify(dataPermissionPolicyRepository, never()).saveAll(any());
    }

    @Test
    void importPoliciesRejectsInvalidScopeValues() {
        List<CreateDataPermissionPolicyAppDto> commands = List.of(new CreateDataPermissionPolicyAppDto("policy-1",
                "role-1", "api.admin.tags.page", "TAG_ID_WHITELIST", List.of()));

        TestIo.input("scopeType", "TAG_ID_WHITELIST");
        TestIo.output("exception", InvalidDataScopeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidDataScopeExceptionDomainException.class,
                () -> service.importPolicies(
                        new com.drizzlepal.domains.auth.application.dto.ImportDataPermissionPoliciesAppDto(commands),
                        "admin-1"));
        verify(dataPermissionPolicyRepository, never()).saveAll(any());
    }
}
