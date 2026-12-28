package com.drizzlepal.domains.auth.application.admin;

import java.util.LinkedHashSet;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.PermissionDeniedException;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.PermissionAppServiceImpl;
import com.drizzlepal.domains.auth.application.dto.CreatePermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdatePermissionAppDto;
import com.drizzlepal.domains.auth.domain.exception.PermissionNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;
import com.drizzlepal.domains.auth.domain.model.aggregate.PermissionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PermissionAdminServiceImplTest {

    private PermissionRepositoryDomainRepository permissionRepository;

    private AuthorizationAppService authorizationService;

    private BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard;

    private PermissionAppServiceImpl service;

    @BeforeEach
    void setUp() {
        permissionRepository = mock(PermissionRepositoryDomainRepository.class);
        authorizationService = mock(AuthorizationAppService.class);
        builtInEntityDeleteGuard = mock(BuiltInEntityDeleteGuardAppPort.class);
        service = new PermissionAppServiceImpl(permissionRepository, authorizationService,
                builtInEntityDeleteGuard, mock(PermissionCachePortDomainPort.class),
                mock(DomainLogger.class));
    }

    @Test
    void createRejectsDuplicateName() {
        when(permissionRepository.existsByNameAndIdNot("用户管理", null)).thenReturn(true);

        TestIo.input("name", "用户管理");
        TestIo.output("exception", PermissionNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(PermissionNameDuplicateExceptionDomainException.class,
                () -> service.create(new CreatePermissionAppDto("p1", "用户管理", new LinkedHashSet<>()), "admin-1"));
        verify(permissionRepository, never()).save(any(PermissionDomainAggregate.class));
    }

    @Test
    void updateRejectsNameTakenByAnotherPermission() {
        PermissionDomainAggregate existing = new PermissionDomainAggregate(new PermissionIdDomainValueObj("p1"), "角色管理",
                new LinkedHashSet<>());
        when(permissionRepository.findById(new PermissionIdDomainValueObj("p1"))).thenReturn(Optional.of(existing));
        when(permissionRepository.existsByNameAndIdNot("用户管理", new PermissionIdDomainValueObj("p1"))).thenReturn(true);

        TestIo.input("permissionId", "p1");
        TestIo.input("name", "用户管理");
        TestIo.output("exception", PermissionNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(PermissionNameDuplicateExceptionDomainException.class,
                () -> service.update(new UpdatePermissionAppDto("p1", "用户管理", new LinkedHashSet<>()), "admin-1"));
    }

    @Test
    void updateAllowsKeepingOwnName() {
        PermissionDomainAggregate existing = new PermissionDomainAggregate(new PermissionIdDomainValueObj("p1"), "用户管理",
                new LinkedHashSet<>());
        when(permissionRepository.findById(new PermissionIdDomainValueObj("p1"))).thenReturn(Optional.of(existing));
        when(permissionRepository.existsByNameAndIdNot("用户管理", new PermissionIdDomainValueObj("p1"))).thenReturn(false);
        when(permissionRepository.save(any(PermissionDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdatePermissionAppDto("p1", "用户管理", new LinkedHashSet<>()), "admin-1");

        TestIo.input("permissionId", "p1");
        TestIo.input("name", "用户管理");
        TestIo.output("name", result.getName());
        assertEquals("用户管理", result.getName());
    }

    @Test
    void deleteByIdDeletesRegularPermission() {
        PermissionDomainAggregate existing = new PermissionDomainAggregate(new PermissionIdDomainValueObj("p1"), "普通权限",
                new LinkedHashSet<>());
        when(permissionRepository.findById(new PermissionIdDomainValueObj("p1"))).thenReturn(Optional.of(existing));

        service.delete("p1", "admin-1");

        TestIo.input("permissionId", "p1");
        TestIo.output("deleted", true);
        verify(permissionRepository).deleteById(new PermissionIdDomainValueObj("p1"));
    }

    @Test
    void deleteRejectsBuiltInPermission() {
        PermissionDomainAggregate existing = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("super.admin.permission"), "超级管理员权限", new LinkedHashSet<>());
        existing.setBuiltIn(true);
        when(permissionRepository.findById(new PermissionIdDomainValueObj("super.admin.permission")))
                .thenReturn(Optional.of(existing));
        doThrow(new PermissionDeniedException("无权访问资源: button.admin.builtin.delete",
                "button.admin.builtin.delete")).when(builtInEntityDeleteGuard).checkAccess();

        TestIo.input("permissionId", "super.admin.permission");
        TestIo.output("exception", PermissionDeniedException.class.getSimpleName());
        assertThrows(PermissionDeniedException.class,
                () -> service.delete("super.admin.permission", "admin-1"));
        verify(permissionRepository, never()).deleteById(any(PermissionIdDomainValueObj.class));
    }

    @Test
    void deleteAllowsBuiltInPermissionWhenBuiltinDeleteGranted() {
        PermissionDomainAggregate existing = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("super.admin.permission"), "超级管理员权限", new LinkedHashSet<>());
        existing.setBuiltIn(true);
        when(permissionRepository.findById(new PermissionIdDomainValueObj("super.admin.permission")))
                .thenReturn(Optional.of(existing));
        doNothing().when(builtInEntityDeleteGuard).checkAccess();

        service.delete("super.admin.permission", "admin-1");

        TestIo.input("permissionId", "super.admin.permission");
        TestIo.output("deleted", true);
        verify(permissionRepository).deleteById(new PermissionIdDomainValueObj("super.admin.permission"));
    }

}
