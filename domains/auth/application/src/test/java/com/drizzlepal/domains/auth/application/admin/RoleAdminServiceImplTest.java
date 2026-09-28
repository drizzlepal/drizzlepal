package com.drizzlepal.domains.auth.application.admin;

import java.util.LinkedHashSet;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.admin.command.CreateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateRoleCommand;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.query.RoleQuery;
import com.drizzlepal.domains.auth.domain.exception.RoleNameDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.RoleRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoleAdminServiceImplTest {

    private RoleRepository roleRepository;

    private AuthorizationService authorizationService;

    private RoleAdminServiceImpl service;

    @BeforeEach
    void setUp() {
        roleRepository = mock(RoleRepository.class);
        authorizationService = mock(AuthorizationService.class);
        service = new RoleAdminServiceImpl(roleRepository, mock(RoleQuery.class), authorizationService,
                mock(PermissionCachePort.class), mock(DomainLogger.class));
    }

    @Test
    void createRejectsDuplicateName() {
        when(roleRepository.existsByNameAndIdNot("管理员", null)).thenReturn(true);

        TestIo.input("name", "管理员");
        TestIo.output("exception", RoleNameDuplicateException.class.getSimpleName());
        assertThrows(RoleNameDuplicateException.class,
                () -> service.create(new CreateRoleCommand("r1", "管理员", new LinkedHashSet<>()), "admin-1"));
        verify(roleRepository, never()).save(any(Role.class));
    }

    @Test
    void updateRejectsNameTakenByAnotherRole() {
        Role existing = new Role(new RoleId("r1"), "普通用户", RoleStatus.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleId("r1"))).thenReturn(Optional.of(existing));
        when(roleRepository.existsByNameAndIdNot("管理员", new RoleId("r1"))).thenReturn(true);

        TestIo.input("roleId", "r1");
        TestIo.input("name", "管理员");
        TestIo.output("exception", RoleNameDuplicateException.class.getSimpleName());
        assertThrows(RoleNameDuplicateException.class,
                () -> service.update(new UpdateRoleCommand("r1", "管理员", new LinkedHashSet<>()), "admin-1"));
    }

    @Test
    void updateAllowsKeepingOwnName() {
        Role existing = new Role(new RoleId("r1"), "管理员", RoleStatus.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleId("r1"))).thenReturn(Optional.of(existing));
        when(roleRepository.existsByNameAndIdNot("管理员", new RoleId("r1"))).thenReturn(false);
        when(roleRepository.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdateRoleCommand("r1", "管理员", new LinkedHashSet<>()), "admin-1");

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
                () -> service.update(new UpdateRoleCommand("r1", "管理员", new LinkedHashSet<>()), "admin-1"));
        verify(roleRepository, never()).findById(any(RoleId.class));
    }

    @Test
    void activateTransitionsInactiveToActive() {
        Role existing = new Role(new RoleId("r1"), "管理员", RoleStatus.INACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleId("r1"))).thenReturn(Optional.of(existing));
        when(roleRepository.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.activate("r1", "admin-1");

        TestIo.input("roleId", "r1");
        TestIo.input("targetStatus", "ACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(RoleStatus.ACTIVE.name(), result.getStatus());
        verify(roleRepository).save(any(Role.class));
    }

    @Test
    void deactivateTransitionsActiveToInactive() {
        Role existing = new Role(new RoleId("r1"), "管理员", RoleStatus.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleId("r1"))).thenReturn(Optional.of(existing));
        when(roleRepository.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.deactivate("r1", "admin-1");

        TestIo.input("roleId", "r1");
        TestIo.input("targetStatus", "INACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(RoleStatus.INACTIVE.name(), result.getStatus());
    }

    @Test
    void activateRejectsActiveRole() {
        Role existing = new Role(new RoleId("r1"), "管理员", RoleStatus.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleId("r1"))).thenReturn(Optional.of(existing));

        TestIo.input("roleId", "r1");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.activate("r1", "admin-1"));
        verify(roleRepository, never()).save(any(Role.class));
    }

    @Test
    void deleteByIdDeletesRegularRole() {
        Role existing = new Role(new RoleId("r1"), "普通角色", RoleStatus.ACTIVE, new LinkedHashSet<>());
        when(roleRepository.findById(new RoleId("r1"))).thenReturn(Optional.of(existing));

        service.delete("r1", "admin-1");

        TestIo.input("roleId", "r1");
        TestIo.output("deleted", true);
        verify(roleRepository).deleteById(new RoleId("r1"));
    }

    @Test
    void deleteRejectsBuiltInRole() {
        Role existing = new Role(new RoleId("super.admin"), "超级管理员", RoleStatus.ACTIVE, new LinkedHashSet<>());
        existing.setBuiltIn(true);
        when(roleRepository.findById(new RoleId("super.admin"))).thenReturn(Optional.of(existing));

        TestIo.input("roleId", "super.admin");
        TestIo.output("exception", BuiltInEntityProtectedException.class.getSimpleName());
        assertThrows(BuiltInEntityProtectedException.class, () -> service.delete("super.admin", "admin-1"));
        verify(roleRepository, never()).deleteById(any(RoleId.class));
    }

    @Test
    void deleteAllowsBuiltInRoleWhenBuiltinDeleteGranted() {
        Role existing = new Role(new RoleId("super.admin"), "超级管理员", RoleStatus.ACTIVE, new LinkedHashSet<>());
        existing.setBuiltIn(true);
        when(roleRepository.findById(new RoleId("super.admin"))).thenReturn(Optional.of(existing));
        when(authorizationService.isResourceGranted("admin-1", "button.admin.builtin.delete")).thenReturn(true);

        service.delete("super.admin", "admin-1");

        TestIo.input("roleId", "super.admin");
        TestIo.input("builtinDeleteGranted", true);
        TestIo.output("deleted", true);
        verify(roleRepository).deleteById(new RoleId("super.admin"));
    }

}
