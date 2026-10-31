package com.drizzlepal.domains.auth.application.admin;

import java.util.LinkedHashSet;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.RoleAppServiceImpl;
import com.drizzlepal.domains.auth.application.dto.CreateRoleAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateRoleAppDto;
import com.drizzlepal.domains.auth.domain.exception.RoleNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.RoleDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.RoleRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoleAdminServiceImplTest {

    private RoleRepositoryDomainRepository roleRepository;

    private AuthorizationAppService authorizationService;

    private RoleAppServiceImpl service;

    @BeforeEach
    void setUp() {
        roleRepository = mock(RoleRepositoryDomainRepository.class);
        authorizationService = mock(AuthorizationAppService.class);
        service = new RoleAppServiceImpl(roleRepository, authorizationService,
                mock(PermissionCachePortDomainPort.class), mock(DomainLogger.class));
    }

    @Test
    void createRejectsDuplicateName() {
        when(roleRepository.existsByNameAndIdNot("管理员", null)).thenReturn(true);

        TestIo.input("name", "管理员");
        TestIo.output("exception", RoleNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(RoleNameDuplicateExceptionDomainException.class,
                () -> service.create(new CreateRoleAppDto("r1", "管理员", new LinkedHashSet<>()), "admin-1"));
        verify(roleRepository, never()).save(any(RoleDomainAggregate.class));
    }

    @Test
    void updateRejectsNameTakenByAnotherRole() {
        RoleDomainAggregate existing = new RoleDomainAggregate(new RoleIdDomainValueObj("r1"), "普通用户",
                RoleStatusDomainEnum.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleIdDomainValueObj("r1"))).thenReturn(Optional.of(existing));
        when(roleRepository.existsByNameAndIdNot("管理员", new RoleIdDomainValueObj("r1"))).thenReturn(true);

        TestIo.input("roleId", "r1");
        TestIo.input("name", "管理员");
        TestIo.output("exception", RoleNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(RoleNameDuplicateExceptionDomainException.class,
                () -> service.update(new UpdateRoleAppDto("r1", "管理员", new LinkedHashSet<>()), "admin-1"));
    }

    @Test
    void updateAllowsKeepingOwnName() {
        RoleDomainAggregate existing = new RoleDomainAggregate(new RoleIdDomainValueObj("r1"), "管理员",
                RoleStatusDomainEnum.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleIdDomainValueObj("r1"))).thenReturn(Optional.of(existing));
        when(roleRepository.existsByNameAndIdNot("管理员", new RoleIdDomainValueObj("r1"))).thenReturn(false);
        when(roleRepository.save(any(RoleDomainAggregate.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdateRoleAppDto("r1", "管理员", new LinkedHashSet<>()), "admin-1");

        TestIo.input("roleId", "r1");
        TestIo.input("name", "管理员");
        TestIo.output("name", result.getName());
        assertEquals("管理员", result.getName());
    }

    @Test
    void updateThrowsWhenNotGranted() {
        doThrow(new RuntimeException("denied")).when(authorizationService).ensureResourceGranted("admin-1",
                "api.admin.roles.update");

        TestIo.input("roleId", "r1");
        TestIo.output("denied", true);
        assertThrows(RuntimeException.class,
                () -> service.update(new UpdateRoleAppDto("r1", "管理员", new LinkedHashSet<>()), "admin-1"));
        verify(roleRepository, never()).findById(any(RoleIdDomainValueObj.class));
    }

    @Test
    void activateTransitionsInactiveToActive() {
        RoleDomainAggregate existing = new RoleDomainAggregate(new RoleIdDomainValueObj("r1"), "管理员",
                RoleStatusDomainEnum.INACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleIdDomainValueObj("r1"))).thenReturn(Optional.of(existing));
        when(roleRepository.save(any(RoleDomainAggregate.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.activate("r1", "admin-1");

        TestIo.input("roleId", "r1");
        TestIo.input("targetStatus", "ACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(RoleStatusDomainEnum.ACTIVE.name(), result.getStatus());
        verify(roleRepository).save(any(RoleDomainAggregate.class));
    }

    @Test
    void deactivateTransitionsActiveToInactive() {
        RoleDomainAggregate existing = new RoleDomainAggregate(new RoleIdDomainValueObj("r1"), "管理员",
                RoleStatusDomainEnum.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleIdDomainValueObj("r1"))).thenReturn(Optional.of(existing));
        when(roleRepository.save(any(RoleDomainAggregate.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.deactivate("r1", "admin-1");

        TestIo.input("roleId", "r1");
        TestIo.input("targetStatus", "INACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(RoleStatusDomainEnum.INACTIVE.name(), result.getStatus());
    }

    @Test
    void activateRejectsActiveRole() {
        RoleDomainAggregate existing = new RoleDomainAggregate(new RoleIdDomainValueObj("r1"), "管理员",
                RoleStatusDomainEnum.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleIdDomainValueObj("r1"))).thenReturn(Optional.of(existing));

        TestIo.input("roleId", "r1");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.activate("r1", "admin-1"));
        verify(roleRepository, never()).save(any(RoleDomainAggregate.class));
    }

    @Test
    void deleteByIdDeletesRegularRole() {
        RoleDomainAggregate existing = new RoleDomainAggregate(new RoleIdDomainValueObj("r1"), "普通角色",
                RoleStatusDomainEnum.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleIdDomainValueObj("r1"))).thenReturn(Optional.of(existing));

        service.delete("r1", "admin-1");

        TestIo.input("roleId", "r1");
        TestIo.output("deleted", true);
        verify(roleRepository).deleteById(new RoleIdDomainValueObj("r1"));
    }

    @Test
    void deleteRejectsBuiltInRole() {
        RoleDomainAggregate existing = new RoleDomainAggregate(new RoleIdDomainValueObj("super.admin"), "超级管理员",
                RoleStatusDomainEnum.ACTIVE, new LinkedHashSet<>());
        existing.setBuiltIn(true);
        when(roleRepository.findById(new RoleIdDomainValueObj("super.admin"))).thenReturn(Optional.of(existing));

        TestIo.input("roleId", "super.admin");
        TestIo.output("exception", BuiltInEntityProtectedExceptionDomainException.class.getSimpleName());
        assertThrows(BuiltInEntityProtectedExceptionDomainException.class,
                () -> service.delete("super.admin", "admin-1"));
        verify(roleRepository, never()).deleteById(any(RoleIdDomainValueObj.class));
    }

    @Test
    void deleteAllowsBuiltInRoleWhenBuiltinDeleteGranted() {
        RoleDomainAggregate existing = new RoleDomainAggregate(new RoleIdDomainValueObj("super.admin"), "超级管理员",
                RoleStatusDomainEnum.ACTIVE, new LinkedHashSet<>());
        existing.setBuiltIn(true);
        when(roleRepository.findById(new RoleIdDomainValueObj("super.admin"))).thenReturn(Optional.of(existing));
        when(authorizationService.isResourceGranted("admin-1", "button.admin.builtin.delete")).thenReturn(true);

        service.delete("super.admin", "admin-1");

        TestIo.input("roleId", "super.admin");
        TestIo.input("builtinDeleteGranted", true);
        TestIo.output("deleted", true);
        verify(roleRepository).deleteById(new RoleIdDomainValueObj("super.admin"));
    }

}
