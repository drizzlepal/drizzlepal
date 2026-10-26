package com.drizzlepal.domains.auth.application.admin;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.auth.application.admin.command.CreateUserCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateUserCommand;
import com.drizzlepal.domains.auth.application.admin.result.UserResult;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.authorization.DataScopeFilter;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundException;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.auth.domain.exception.UsernameDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.application.query.UserQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserAdminServiceImplTest {

    private UserRepository userRepository;
    private UserQuery userQuery;
    private PasswordEncoder passwordEncoder;

    private AuthorizationService authorizationService;
    private UserAdminServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        userQuery = mock(UserQuery.class);
        passwordEncoder = mock(PasswordEncoder.class);
        authorizationService = mock(AuthorizationService.class);
        service = new UserAdminServiceImpl(userRepository, userQuery, passwordEncoder, authorizationService,
                mock(PermissionCachePort.class), mock(DomainLogger.class));
    }

    @Test
    void createSavesUserAndReturnsResult() {
        Set<String> roleIds = new LinkedHashSet<>();
        roleIds.add("r1");
        CreateUserCommand command = new CreateUserCommand("u1", "testuser", "plain-pwd", "t@t.com", "123456", roleIds);
        when(passwordEncoder.encode("plain-pwd")).thenReturn("encoded-pwd");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResult result = service.create(command, "admin-1");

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
        verify(userRepository).save(any(User.class));
    }

    @Test
    void createThrowsWhenUsernameTaken() {
        CreateUserCommand command = new CreateUserCommand("u2", "taken", "plain-pwd", "t@t.com", "123456",
                new LinkedHashSet<>());
        when(userRepository.existsByUsername("taken")).thenReturn(true);

        TestIo.input("username", "taken");
        TestIo.output("exception", UsernameDuplicateException.class.getSimpleName());
        assertThrows(UsernameDuplicateException.class, () -> service.create(command, "admin-1"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void createThrowsWhenNotGranted() {
        CreateUserCommand command = new CreateUserCommand("u2", "nogrant", "plain-pwd", "t@t.com", "123456",
                new LinkedHashSet<>());
        doThrow(new AccessDeniedException("denied")).when(authorizationService).ensureResourceGranted("admin-1",
                "api.admin.users.create");

        TestIo.input("username", "nogrant");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.create(command, "admin-1"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateFindsThenSavesUser() {
        Set<String> roleIds = new LinkedHashSet<>();
        roleIds.add("r2");
        UpdateUserCommand command = new UpdateUserCommand("u1", "new@t.com", "999", roleIds);
        UserId userId = new UserId("u1");
        Set<RoleId> existingRoles = new LinkedHashSet<>();
        existingRoles.add(new RoleId("r1"));
        User existingUser = new User(userId, "testuser", new Password("old-pwd"), "old@t.com", "111", existingRoles,
                UserStatus.ACTIVE);
        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResult result = service.update(command, "admin-1");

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
        verify(userRepository).save(any(User.class));
    }

    @Test
    void findByIdReturnsUser() {
        UserId userId = new UserId("u1");
        Set<RoleId> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleId("r1"));
        User user = new User(userId, "testuser", new Password("pwd"), "t@t.com", "123", roleIds, UserStatus.ACTIVE);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UserResult result = service.findById("u1", "admin-1");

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
        when(userRepository.findById(any(UserId.class))).thenReturn(Optional.empty());
        TestIo.input("userId", "nonexistent");
        TestIo.output("exception", EntityNotFoundException.class.getSimpleName());
        assertThrows(EntityNotFoundException.class, () -> service.findById("nonexistent", "admin-1"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void pageDelegatesToQueryAndConverts() {
        Pageable pageable = new Pageable(1, 10);
        Set<RoleId> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleId("r1"));
        User user = new User(new UserId("u1"), "testuser", new Password("pwd"), "t@t.com", "123", roleIds,
                UserStatus.ACTIVE);
        PageResult<User> userPage = new PageResult<>(List.of(user), 1L, 1, 10);
        when(userQuery.findPage(1, 10, "test")).thenReturn(userPage);
        when(authorizationService.resolveDataScopeFilter("admin-1", "api.admin.users.page"))
                .thenReturn(DataScopeFilter.allowAll());

        PageResult<UserResult> resultPage = service.page(pageable, "test", "admin-1");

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
        verify(userQuery).findPage(1, 10, "test");
    }

    @Test
    void deleteById() {
        User user = buildExistingUser("u1", UserStatus.ACTIVE);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));
        service.delete("u1", "admin-1");
        TestIo.input("userId", "u1");
        TestIo.output("deleted", true);
        verify(userRepository).deleteById(new UserId("u1"));
    }

    @Test
    void deleteRejectsBuiltInUser() {
        User user = buildExistingUser("u1", UserStatus.ACTIVE);
        user.setBuiltIn(true);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));
        TestIo.input("userId", "u1");
        TestIo.output("exception", BuiltInEntityProtectedException.class.getSimpleName());
        assertThrows(BuiltInEntityProtectedException.class, () -> service.delete("u1", "admin-1"));
        verify(userRepository, never()).deleteById(any(UserId.class));
    }

    @Test
    void deleteAllowsBuiltInUserWhenBuiltinDeleteGranted() {
        User user = buildExistingUser("u1", UserStatus.ACTIVE);
        user.setBuiltIn(true);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));
        when(authorizationService.isResourceGranted("admin-1", "button.admin.builtin.delete")).thenReturn(true);
        service.delete("u1", "admin-1");
        TestIo.input("userId", "u1");
        TestIo.input("builtinDeleteGranted", true);
        TestIo.output("deleted", true);
        verify(userRepository).deleteById(new UserId("u1"));
    }

    private User buildExistingUser(String id, UserStatus status) {
        return new User(new UserId(id), "testuser", new Password("pwd"), "t@t.com", "123", new LinkedHashSet<>(),
                status);
    }

    @Test
    void activateTransitionsInactiveToActive() {
        User user = buildExistingUser("u1", UserStatus.INACTIVE);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResult result = service.activate("u1", "admin-1");

        TestIo.input("userId", "u1");
        TestIo.input("targetStatus", "ACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(UserStatus.ACTIVE.name(), result.getStatus());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void activateRejectsLockedUser() {
        User user = buildExistingUser("u1", UserStatus.LOCKED);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));

        TestIo.input("userId", "u1");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.activate("u1", "admin-1"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void deactivateTransitionsActiveToInactive() {
        User user = buildExistingUser("u1", UserStatus.ACTIVE);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResult result = service.deactivate("u1", "admin-1");

        TestIo.input("userId", "u1");
        TestIo.input("targetStatus", "INACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(UserStatus.INACTIVE.name(), result.getStatus());
    }

    @Test
    void lockTransitionsActiveToLocked() {
        User user = buildExistingUser("u1", UserStatus.ACTIVE);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResult result = service.lock("u1", "admin-1");

        TestIo.input("userId", "u1");
        TestIo.input("targetStatus", "LOCKED");
        TestIo.output("status", result.getStatus());
        assertEquals(UserStatus.LOCKED.name(), result.getStatus());
    }

    @Test
    void lockRejectsInactiveUser() {
        User user = buildExistingUser("u1", UserStatus.INACTIVE);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));

        TestIo.input("userId", "u1");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.lock("u1", "admin-1"));
    }

    @Test
    void unlockTransitionsLockedToActive() {
        User user = buildExistingUser("u1", UserStatus.LOCKED);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResult result = service.unlock("u1", "admin-1");

        TestIo.input("userId", "u1");
        TestIo.input("targetStatus", "ACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(UserStatus.ACTIVE.name(), result.getStatus());
    }

    @Test
    void unlockRejectsInactiveUser() {
        User user = buildExistingUser("u1", UserStatus.INACTIVE);
        when(userRepository.findById(new UserId("u1"))).thenReturn(Optional.of(user));

        TestIo.input("userId", "u1");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.unlock("u1", "admin-1"));
    }

}
