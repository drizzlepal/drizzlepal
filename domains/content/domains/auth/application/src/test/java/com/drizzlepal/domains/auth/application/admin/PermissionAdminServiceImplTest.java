package com.drizzlepal.domains.auth.application.admin;

import java.util.LinkedHashSet;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.admin.command.CreatePermissionCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdatePermissionCommand;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.query.PermissionQuery;
import com.drizzlepal.domains.auth.domain.exception.PermissionNameDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PermissionAdminServiceImplTest {

    private PermissionRepository permissionRepository;

    private AuthorizationService authorizationService;

    private PermissionAdminServiceImpl service;

    @BeforeEach
    void setUp() {
        permissionRepository = mock(PermissionRepository.class);
        authorizationService = mock(AuthorizationService.class);
        service = new PermissionAdminServiceImpl(permissionRepository, mock(PermissionQuery.class),
                authorizationService, mock(PermissionCachePort.class), mock(DomainLogger.class));
    }

    @Test
    void createRejectsDuplicateName() {
        when(permissionRepository.existsByNameAndIdNot("用户管理", null)).thenReturn(true);

        TestIo.input("name", "用户管理");
        TestIo.output("exception", PermissionNameDuplicateException.class.getSimpleName());
        assertThrows(PermissionNameDuplicateException.class,
                () -> service.create(new CreatePermissionCommand("p1", "用户管理", new LinkedHashSet<>()), "admin-1"));
        verify(permissionRepository, never()).save(any(Permission.class));
    }

    @Test
    void updateRejectsNameTakenByAnotherPermission() {
        Permission existing = new Permission(new PermissionId("p1"), "角色管理", new LinkedHashSet<>());
        when(permissionRepository.findById(new PermissionId("p1"))).thenReturn(Optional.of(existing));
        when(permissionRepository.existsByNameAndIdNot("用户管理", new PermissionId("p1"))).thenReturn(true);

        TestIo.input("permissionId", "p1");
        TestIo.input("name", "用户管理");
        TestIo.output("exception", PermissionNameDuplicateException.class.getSimpleName());
        assertThrows(PermissionNameDuplicateException.class,
                () -> service.update(new UpdatePermissionCommand("p1", "用户管理", new LinkedHashSet<>()), "admin-1"));
    }

    @Test
    void updateAllowsKeepingOwnName() {
        Permission existing = new Permission(new PermissionId("p1"), "用户管理", new LinkedHashSet<>());
        when(permissionRepository.findById(new PermissionId("p1"))).thenReturn(Optional.of(existing));
        when(permissionRepository.existsByNameAndIdNot("用户管理", new PermissionId("p1"))).thenReturn(false);
        when(permissionRepository.save(any(Permission.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdatePermissionCommand("p1", "用户管理", new LinkedHashSet<>()), "admin-1");

        TestIo.input("permissionId", "p1");
        TestIo.input("name", "用户管理");
        TestIo.output("name", result.getName());
        assertEquals("用户管理", result.getName());
    }

    @Test
    void deleteThrowsWhenNotGranted() {
        doThrow(new RuntimeException("denied")).when(authorizationService).ensureResourceGranted("admin-1",
                "api.admin.permissions.delete");

        TestIo.input("permissionId", "p1");
        TestIo.output("denied", true);
        assertThrows(RuntimeException.class, () -> service.delete("p1", "admin-1"));
        verify(permissionRepository, never()).deleteById(any(PermissionId.class));
    }

    @Test
    void deleteByIdDeletesRegularPermission() {
        Permission existing = new Permission(new PermissionId("p1"), "普通权限", new LinkedHashSet<>());
        when(permissionRepository.findById(new PermissionId("p1"))).thenReturn(Optional.of(existing));

        service.delete("p1", "admin-1");

        TestIo.input("permissionId", "p1");
        TestIo.output("deleted", true);
        verify(permissionRepository).deleteById(new PermissionId("p1"));
    }

    @Test
    void deleteRejectsBuiltInPermission() {
        Permission existing = new Permission(new PermissionId("super.admin.permission"), "超级管理员权限",
                new LinkedHashSet<>());
        existing.setBuiltIn(true);
        when(permissionRepository.findById(new PermissionId("super.admin.permission")))
                .thenReturn(Optional.of(existing));

        TestIo.input("permissionId", "super.admin.permission");
        TestIo.output("exception", BuiltInEntityProtectedException.class.getSimpleName());
        assertThrows(BuiltInEntityProtectedException.class, () -> service.delete("super.admin.permission", "admin-1"));
        verify(permissionRepository, never()).deleteById(any(PermissionId.class));
    }

    @Test
    void deleteAllowsBuiltInPermissionWhenBuiltinDeleteGranted() {
        Permission existing = new Permission(new PermissionId("super.admin.permission"), "超级管理员权限",
                new LinkedHashSet<>());
        existing.setBuiltIn(true);
        when(permissionRepository.findById(new PermissionId("super.admin.permission")))
                .thenReturn(Optional.of(existing));
        when(authorizationService.isResourceGranted("admin-1", "button.admin.builtin.delete")).thenReturn(true);

        service.delete("super.admin.permission", "admin-1");

        TestIo.input("permissionId", "super.admin.permission");
        TestIo.input("builtinDeleteGranted", true);
        TestIo.output("deleted", true);
        verify(permissionRepository).deleteById(new PermissionId("super.admin.permission"));
    }

}
