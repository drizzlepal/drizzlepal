package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.domain.service.DomainService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.AccountLockedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.InactiveUserExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthDomainServiceDomainServiceTest implements DomainService {

    private final PasswordEncoderDomainPort encoder = mock(PasswordEncoderDomainPort.class);

    private final AuthDomainAppService service = new AuthDomainAppService(mock(DomainLogger.class));

    private UserDomainAggregate activeUser;

    @BeforeEach
    void setUp() {
        PasswordDomainValueObj password = new PasswordDomainValueObj("encoded-pw");
        activeUser = new UserDomainAggregate(new UserIdDomainValueObj("user-1"), "testuser", password,
                "test@example.com", "13800138000", Set.of(new RoleIdDomainValueObj("role-1")),
                UserStatusDomainEnum.ACTIVE);
    }

    @Test
    void shouldAuthenticateWhenUserPresentActiveAndPasswordMatches() {
        when(encoder.matches("correct-pw", "encoded-pw")).thenReturn(true);
        UserDomainAggregate result = service.authenticate(Optional.of(activeUser), "correct-pw", encoder, 5,
                Duration.ofMinutes(30), LocalDateTime.now());
        TestIo.input("username", activeUser.getUsername());
        TestIo.input("rawPassword", "correct-pw");
        TestIo.output("user", result.getId().getValue());
        assertEquals(activeUser, result);
    }

    @Test
    void shouldThrowWhenUserIsAbsent() {
        AuthenticationFailedExceptionDomainException ex = assertThrows(
                AuthenticationFailedExceptionDomainException.class, () -> service.authenticate(Optional.empty(),
                        "any-pw", encoder, 5, Duration.ofMinutes(30), LocalDateTime.now()));
        TestIo.input("username", "unknown");
        TestIo.input("rawPassword", "any-pw");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("用户名或密码错误", ex.getMessage());
    }

    @Test
    void shouldThrowWhenUserIsInactive() {
        UserDomainAggregate inactiveUser = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "u",
                new PasswordDomainValueObj("e"), "e@m.com", "138", Set.of(), UserStatusDomainEnum.INACTIVE);
        TestIo.input("userStatus", inactiveUser.getStatus());
        TestIo.output("exception", InactiveUserExceptionDomainException.class.getSimpleName());
        assertThrows(InactiveUserExceptionDomainException.class, () -> service.authenticate(Optional.of(inactiveUser),
                "pw", encoder, 5, Duration.ofMinutes(30), LocalDateTime.now()));
    }

    @Test
    void shouldThrowWhenUserIsLocked() {
        UserDomainAggregate lockedUser = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "u",
                new PasswordDomainValueObj("e"), "e@m.com", "138", Set.of(), UserStatusDomainEnum.LOCKED);
        TestIo.input("userStatus", lockedUser.getStatus());
        TestIo.output("exception", InactiveUserExceptionDomainException.class.getSimpleName());
        assertThrows(InactiveUserExceptionDomainException.class, () -> service.authenticate(Optional.of(lockedUser),
                "pw", encoder, 5, Duration.ofMinutes(30), LocalDateTime.now()));
    }

    @Test
    void shouldThrowWhenUserIsDeleted() {
        UserDomainAggregate deletedUser = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "u",
                new PasswordDomainValueObj("e"), "e@m.com", "138", Set.of(), UserStatusDomainEnum.DELETED);
        TestIo.input("userStatus", deletedUser.getStatus());
        TestIo.output("exception", InactiveUserExceptionDomainException.class.getSimpleName());
        assertThrows(InactiveUserExceptionDomainException.class, () -> service.authenticate(Optional.of(deletedUser),
                "pw", encoder, 5, Duration.ofMinutes(30), LocalDateTime.now()));
    }

    @Test
    void shouldThrowWhenPasswordDoesNotMatch() {
        when(encoder.matches("wrong-pw", "encoded-pw")).thenReturn(false);
        AuthenticationFailedExceptionDomainException ex = assertThrows(
                AuthenticationFailedExceptionDomainException.class, () -> service.authenticate(Optional.of(activeUser),
                        "wrong-pw", encoder, 5, Duration.ofMinutes(30), LocalDateTime.now()));
        TestIo.input("rawPassword", "wrong-pw");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("用户名或密码错误", ex.getMessage());
    }

    @Test
    void shouldThrowWhenUserIsLockedByLockout() {
        UserDomainAggregate locked = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "u",
                new PasswordDomainValueObj("e"), "e@m.com", "138", Set.of(), UserStatusDomainEnum.ACTIVE, 0,
                LocalDateTime.now().plusMinutes(30));
        AccountLockedExceptionDomainException ex = assertThrows(AccountLockedExceptionDomainException.class,
                () -> service.authenticate(Optional.of(locked), "pw", encoder, 5, Duration.ofMinutes(30),
                        LocalDateTime.now()));
        TestIo.output("exception", AccountLockedExceptionDomainException.class.getSimpleName());
        TestIo.output("message", ex.getMessage());
        assertEquals("密码错误次数过多，账号已被锁定", ex.getMessage());
    }

    @Test
    void shouldIncrementFailureCountAndLockAfterMaxAttempts() {
        when(encoder.matches("wrong-pw", "e")).thenReturn(false);
        UserDomainAggregate user = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "u",
                new PasswordDomainValueObj("e"), "e@m.com", "138", Set.of(), UserStatusDomainEnum.ACTIVE);
        LocalDateTime now = LocalDateTime.now();
        assertThrows(AuthenticationFailedExceptionDomainException.class,
                () -> service.authenticate(Optional.of(user), "wrong-pw", encoder, 3, Duration.ofMinutes(30), now));
        assertEquals(1, user.getFailedLoginCount());
        assertThrows(AuthenticationFailedExceptionDomainException.class,
                () -> service.authenticate(Optional.of(user), "wrong-pw", encoder, 3, Duration.ofMinutes(30), now));
        assertEquals(2, user.getFailedLoginCount());
        assertThrows(AuthenticationFailedExceptionDomainException.class,
                () -> service.authenticate(Optional.of(user), "wrong-pw", encoder, 3, Duration.ofMinutes(30), now));
        assertEquals(0, user.getFailedLoginCount());
        assertTrue(user.isLocked(now));
        assertThrows(AccountLockedExceptionDomainException.class,
                () -> service.authenticate(Optional.of(user), "wrong-pw", encoder, 3, Duration.ofMinutes(30), now));
        TestIo.output("failedLoginCount", user.getFailedLoginCount());
        TestIo.output("locked", user.isLocked(now));
    }

    @Test
    void shouldResetFailureStateOnSuccessfulLogin() {
        when(encoder.matches("correct-pw", "e")).thenReturn(true);
        UserDomainAggregate user = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "u",
                new PasswordDomainValueObj("e"), "e@m.com", "138", Set.of(), UserStatusDomainEnum.ACTIVE, 4,
                LocalDateTime.now().minusMinutes(1));
        LocalDateTime now = LocalDateTime.now();
        service.authenticate(Optional.of(user), "correct-pw", encoder, 5, Duration.ofMinutes(30), now);
        assertEquals(0, user.getFailedLoginCount());
        assertFalse(user.isLocked(now));
        TestIo.output("failedLoginCount", user.getFailedLoginCount());
        TestIo.output("locked", user.isLocked(now));
    }

    @Test
    void ensureUserActiveShouldPassWhenActive() {
        TestIo.input("userStatus", activeUser.getStatus());
        TestIo.output("noException", true);
        assertDoesNotThrow(() -> service.ensureUserActive(activeUser));
    }

    @Test
    void ensureUserActiveShouldThrowWhenInactive() {
        UserDomainAggregate inactiveUser = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "u",
                new PasswordDomainValueObj("e"), "e@m.com", "138", Set.of(), UserStatusDomainEnum.INACTIVE);
        TestIo.input("userStatus", inactiveUser.getStatus());
        TestIo.output("exception", InactiveUserExceptionDomainException.class.getSimpleName());
        assertThrows(InactiveUserExceptionDomainException.class, () -> service.ensureUserActive(inactiveUser));
    }

    @Test
    void ensureUserActiveShouldThrowWhenLocked() {
        UserDomainAggregate lockedUser = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "u",
                new PasswordDomainValueObj("e"), "e@m.com", "138", Set.of(), UserStatusDomainEnum.LOCKED);
        TestIo.input("userStatus", lockedUser.getStatus());
        TestIo.output("exception", InactiveUserExceptionDomainException.class.getSimpleName());
        assertThrows(InactiveUserExceptionDomainException.class, () -> service.ensureUserActive(lockedUser));
    }

    @Test
    void ensureUserActiveShouldThrowWhenDeleted() {
        UserDomainAggregate deletedUser = new UserDomainAggregate(new UserIdDomainValueObj("u1"), "u",
                new PasswordDomainValueObj("e"), "e@m.com", "138", Set.of(), UserStatusDomainEnum.DELETED);
        TestIo.input("userStatus", deletedUser.getStatus());
        TestIo.output("exception", InactiveUserExceptionDomainException.class.getSimpleName());
        assertThrows(InactiveUserExceptionDomainException.class, () -> service.ensureUserActive(deletedUser));
    }

}
