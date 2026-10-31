package com.drizzlepal.domains.auth.application.admin;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.UserAppServiceImpl;
import com.drizzlepal.domains.auth.application.dto.CreateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.DataScopeFilterAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.UserAppDto;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.auth.domain.exception.UsernameDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserAdminServiceImplTest {

    private UserRepositoryDomainRepository userRepository;
    private PasswordEncoderDomainPort passwordEncoder;

    private AuthorizationAppService authorizationService;
    private UserAppServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepositoryDomainRepository.class);
        passwordEncoder = mock(PasswordEncoderDomainPort.class);
        authorizationService = mock(AuthorizationAppService.class);
        service = new UserAppServiceImpl(userRepository, passwordEncoder, authorizationService,
                mock(PermissionCachePortDomainPort.class), mock(DomainLogger.class));
    }

    @Test
    void createSavesUserAndReturnsResult() {
        Set<String> roleIds = new LinkedHashSet<>();
        roleIds.add("r1");
        CreateUserAppDto command = new CreateUserAppDto("u1", "testuser", "plain-pwd", "t@t.com", "123456", roleIds);
        when(passwordEncoder.encode("plain-pwd")).thenReturn("encoded-pwd");
        when(userRepository.save(any(UserDomainAggregate.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserAppDto result = service.create(command, "admin-1");

        TestIo.input("username", "testuser");
        TestIo.input("status", "ACTIVE");
        TestIo.output("id", result.getId());
        TestIo.output("username", result.getUsername());
        TestIo.output("email", result.getEmail());
        TestIo.output("mobile", result.getMobile());
        TestIo.output("status", result.getStatus());
        TestIo.output("roleIds", result.getRoleIds());
        assertNotNull(result);
        assertEquals("u1", result.getId());
        assertEquals("testuser", result.getUsername());
        assertEquals("t@t.com", result.getEmail());
        assertEquals("123456", result.getMobile());
        assertEquals("ACTIVE", result.getStatus());
        assertTrue(result.getRoleIds().contains("r1"));
        verify(userRepository).save(any(UserDomainAggregate.class));
    }

    @Test
    void createThrowsWhenUsernameTaken() {
        CreateUserAppDto command = new CreateUserAppDto("u2", "taken", "plain-pwd", "t@t.com", "123456",
                new LinkedHashSet<>());
        when(userRepository.existsByUsername("taken")).thenReturn(true);

        TestIo.input("username", "taken");
        TestIo.output("exception", UsernameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(UsernameDuplicateExceptionDomainException.class, () -> service.create(command, "admin-1"));
        verify(userRepository, never()).save(any(UserDomainAggregate.class));
    }

    @Test
    void createThrowsWhenNotGranted() {
        CreateUserAppDto command = new CreateUserAppDto("u2", "nogrant", "plain-pwd", "t@t.com", "123456",
                new LinkedHashSet<>());
        doThrow(new AccessDeniedException("denied")).when(authorizationService).ensureResourceGranted("admin-1",
                "api.admin.users.create");

        TestIo.input("username", "nogrant");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.create(command, "admin-1"));
        verify(userRepository, never()).save(any(UserDomainAggregate.class));
    }

    @Test
    void updateFindsThenSavesUser() {
        Set<String> roleIds = new LinkedHashSet<>();
        roleIds.add("r2");
        UpdateUserAppDto command = new UpdateUserAppDto("u1", "new@t.com", "999", roleIds);
        UserIdDomainValueObj userId = new UserIdDomainValueObj("u1");
        Set<RoleIdDomainValueObj> existingRoles = new LinkedHashSet<>();
        existingRoles.add(new RoleIdDomainValueObj("r1"));
        UserDomainAggregate existingUser = new UserDomainAggregate(userId, "testuser",
                new PasswordDomainValueObj("old-pwd"), "old@t.com", "111", existingRoles, UserStatusDomainEnum.ACTIVE);
        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(UserDomainAggregate.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserAppDto result = service.update(command, "admin-1");

        TestIo.input("userId", "u1");
        TestIo.input("newEmail", "new@t.com");
        TestIo.input("newMobile", "999");
        TestIo.input("newStatus", "ACTIVE");
        TestIo.output("id", result.getId());
        TestIo.output("email", result.getEmail());
        TestIo.output("mobile", result.getMobile());
        TestIo.output("status", result.getStatus());
        TestIo.output("roleIds", result.getRoleIds());
        assertNotNull(result);
        assertEquals("u1", result.getId());
        assertEquals("testuser", result.getUsername());
        assertEquals("new@t.com", result.getEmail());
        assertEquals("999", result.getMobile());
        assertEquals("ACTIVE", result.getStatus());
        assertTrue(result.getRoleIds().contains("r2"));
        verify(userRepository).findById(userId);
        verify(userRepository).save(any(UserDomainAggregate.class));
    }

    @Test
    void findByIdReturnsUser() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj("u1");
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleIdDomainValueObj("r1"));
        UserDomainAggregate user = new UserDomainAggregate(userId, "testuser", new PasswordDomainValueObj("pwd"),
                "t@t.com", "123", roleIds, UserStatusDomainEnum.ACTIVE);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UserAppDto result = service.findById("u1", "admin-1");

        TestIo.input("userId", "u1");
        TestIo.output("id", result.getId());
        TestIo.output("username", result.getUsername());
        assertNotNull(result);
        assertEquals("u1", result.getId());
        assertEquals("testuser", result.getUsername());
        verify(userRepository).findById(userId);
    }

    @Test
    void findByIdThrowsWhenUserNotFound() {
        when(userRepository.findById(any(UserIdDomainValueObj.class))).thenReturn(Optional.empty());
        TestIo.input("userId", "nonexistent");
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class, () -> service.findById("nonexistent", "admin-1"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void pageDelegatesToQueryAndConverts() {
        Pageable pageable = new Pageable(1, 10);
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleIdDomainValueObj("r1"));
        UserDomainAggregate user = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "testuser",
                new PasswordDomainValueObj("pwd"), "t@t.com", "123", roleIds, UserStatusDomainEnum.ACTIVE);
        PageResult<UserDomainAggregate> userPage = new PageResult<>(List.of(user), 1L, 1, 10);
        when(userRepository.findPage(1, 10, "test")).thenReturn(userPage);
        when(authorizationService.resolveDataScopeFilter("admin-1", "api.admin.users.page"))
                .thenReturn(DataScopeFilterAppDto.allowAll());

        PageResult<UserAppDto> resultPage = service.page(pageable, "test", "admin-1");

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.input("keyword", "test");
        TestIo.output("total", resultPage.getTotal());
        TestIo.output("recordCount", resultPage.getRecords().size());
        TestIo.output("firstRecordId", resultPage.getRecords().get(0).getId());
        assertNotNull(resultPage);
        assertEquals(1L, resultPage.getTotal());
        assertEquals(1, resultPage.getRecords().size());
        assertEquals("u1", resultPage.getRecords().get(0).getId());
        verify(userRepository).findPage(1, 10, "test");
    }

    @Test
    void deleteById() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.ACTIVE);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        service.delete("u1", "admin-1");
        TestIo.input("userId", "u1");
        TestIo.output("deleted", true);
        verify(userRepository).deleteById(new UserIdDomainValueObj("u1"));
    }

    @Test
    void deleteRejectsBuiltInUser() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.ACTIVE);
        user.setBuiltIn(true);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        TestIo.input("userId", "u1");
        TestIo.output("exception", BuiltInEntityProtectedExceptionDomainException.class.getSimpleName());
        assertThrows(BuiltInEntityProtectedExceptionDomainException.class, () -> service.delete("u1", "admin-1"));
        verify(userRepository, never()).deleteById(any(UserIdDomainValueObj.class));
    }

    @Test
    void deleteAllowsBuiltInUserWhenBuiltinDeleteGranted() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.ACTIVE);
        user.setBuiltIn(true);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        when(authorizationService.isResourceGranted("admin-1", "button.admin.builtin.delete")).thenReturn(true);
        service.delete("u1", "admin-1");
        TestIo.input("userId", "u1");
        TestIo.input("builtinDeleteGranted", true);
        TestIo.output("deleted", true);
        verify(userRepository).deleteById(new UserIdDomainValueObj("u1"));
    }

    private UserDomainAggregate buildExistingUser(String id, UserStatusDomainEnum status) {
        return new UserDomainAggregate(new UserIdDomainValueObj(id), "testuser", new PasswordDomainValueObj("pwd"),
                "t@t.com", "123", new LinkedHashSet<>(), status);
    }

    @Test
    void activateTransitionsInactiveToActive() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.INACTIVE);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        when(userRepository.save(any(UserDomainAggregate.class))).thenAnswer(inv -> inv.getArgument(0));

        UserAppDto result = service.activate("u1", "admin-1");

        TestIo.input("userId", "u1");
        TestIo.input("targetStatus", "ACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(UserStatusDomainEnum.ACTIVE.name(), result.getStatus());
        verify(userRepository).save(any(UserDomainAggregate.class));
    }

    @Test
    void activateRejectsLockedUser() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.LOCKED);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));

        TestIo.input("userId", "u1");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.activate("u1", "admin-1"));
        verify(userRepository, never()).save(any(UserDomainAggregate.class));
    }

    @Test
    void deactivateTransitionsActiveToInactive() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.ACTIVE);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        when(userRepository.save(any(UserDomainAggregate.class))).thenAnswer(inv -> inv.getArgument(0));

        UserAppDto result = service.deactivate("u1", "admin-1");

        TestIo.input("userId", "u1");
        TestIo.input("targetStatus", "INACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(UserStatusDomainEnum.INACTIVE.name(), result.getStatus());
    }

    @Test
    void lockTransitionsActiveToLocked() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.ACTIVE);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        when(userRepository.save(any(UserDomainAggregate.class))).thenAnswer(inv -> inv.getArgument(0));

        UserAppDto result = service.lock("u1", "admin-1");

        TestIo.input("userId", "u1");
        TestIo.input("targetStatus", "LOCKED");
        TestIo.output("status", result.getStatus());
        assertEquals(UserStatusDomainEnum.LOCKED.name(), result.getStatus());
    }

    @Test
    void lockRejectsInactiveUser() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.INACTIVE);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));

        TestIo.input("userId", "u1");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.lock("u1", "admin-1"));
    }

    @Test
    void unlockTransitionsLockedToActive() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.LOCKED);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        when(userRepository.save(any(UserDomainAggregate.class))).thenAnswer(inv -> inv.getArgument(0));

        UserAppDto result = service.unlock("u1", "admin-1");

        TestIo.input("userId", "u1");
        TestIo.input("targetStatus", "ACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(UserStatusDomainEnum.ACTIVE.name(), result.getStatus());
    }

    @Test
    void unlockRejectsInactiveUser() {
        UserDomainAggregate user = buildExistingUser("u1", UserStatusDomainEnum.INACTIVE);
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));

        TestIo.input("userId", "u1");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.unlock("u1", "admin-1"));
    }

}
