package com.drizzlepal.domains.auth.application.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.AccountLockedException;
import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedException;
import com.drizzlepal.domains.auth.domain.exception.InactiveUserException;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthDomainServiceTest {

    private final PasswordEncoder encoder = mock(PasswordEncoder.class);

    private final AuthDomainAppService service = new AuthDomainAppService(mock(DomainLogger.class));

    private User activeUser;

    @BeforeEach
    void setUp() {
        Password password = new Password("encoded-pw");
        activeUser = new User(new UserId("user-1"), "testuser", password, "test@example.com", "13800138000",
                Set.of(new RoleId("role-1")), UserStatus.ACTIVE);
    }

    @Test
    void shouldAuthenticateWhenUserPresentActiveAndPasswordMatches() {
        when(encoder.matches("correct-pw", "encoded-pw")).thenReturn(true);
        User result = service.authenticate(Optional.of(activeUser), "correct-pw", encoder, 5, Duration.ofMinutes(30),
                LocalDateTime.now());
        TestIo.input("username", activeUser.getUsername());
        TestIo.input("rawPassword", "correct-pw");
        TestIo.output("user", result.getId().getValue());
        assertEquals(activeUser, result);
    }

    @Test
    void shouldThrowWhenUserIsAbsent() {
        AuthenticationFailedException ex = assertThrows(AuthenticationFailedException.class, () -> service
                .authenticate(Optional.empty(), "any-pw", encoder, 5, Duration.ofMinutes(30), LocalDateTime.now()));
        TestIo.input("username", "unknown");
        TestIo.input("rawPassword", "any-pw");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("用户名或密码错误", ex.getMessage());
    }

    @Test
    void shouldThrowWhenUserIsInactive() {
        User inactiveUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.INACTIVE);
        TestIo.input("userStatus", inactiveUser.getStatus());
        TestIo.output("exception", InactiveUserException.class.getSimpleName());
        assertThrows(InactiveUserException.class, () -> service.authenticate(Optional.of(inactiveUser), "pw", encoder,
                5, Duration.ofMinutes(30), LocalDateTime.now()));
    }

    @Test
    void shouldThrowWhenUserIsLocked() {
        User lockedUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.LOCKED);
        TestIo.input("userStatus", lockedUser.getStatus());
        TestIo.output("exception", InactiveUserException.class.getSimpleName());
        assertThrows(InactiveUserException.class, () -> service.authenticate(Optional.of(lockedUser), "pw", encoder, 5,
                Duration.ofMinutes(30), LocalDateTime.now()));
    }

    @Test
    void shouldThrowWhenUserIsDeleted() {
        User deletedUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.DELETED);
        TestIo.input("userStatus", deletedUser.getStatus());
        TestIo.output("exception", InactiveUserException.class.getSimpleName());
        assertThrows(InactiveUserException.class, () -> service.authenticate(Optional.of(deletedUser), "pw", encoder, 5,
                Duration.ofMinutes(30), LocalDateTime.now()));
    }

    @Test
    void shouldThrowWhenPasswordDoesNotMatch() {
        when(encoder.matches("wrong-pw", "encoded-pw")).thenReturn(false);
        AuthenticationFailedException ex = assertThrows(AuthenticationFailedException.class,
                () -> service.authenticate(Optional.of(activeUser), "wrong-pw", encoder, 5, Duration.ofMinutes(30),
                        LocalDateTime.now()));
        TestIo.input("rawPassword", "wrong-pw");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("用户名或密码错误", ex.getMessage());
    }

    @Test
    void shouldThrowWhenUserIsLockedByLockout() {
        User locked = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(), UserStatus.ACTIVE,
                0, LocalDateTime.now().plusMinutes(30));
        AccountLockedException ex = assertThrows(AccountLockedException.class, () -> service
                .authenticate(Optional.of(locked), "pw", encoder, 5, Duration.ofMinutes(30), LocalDateTime.now()));
        TestIo.output("exception", AccountLockedException.class.getSimpleName());
        TestIo.output("message", ex.getMessage());
        assertEquals("密码错误次数过多，账号已被锁定", ex.getMessage());
    }

    @Test
    void shouldIncrementFailureCountAndLockAfterMaxAttempts() {
        when(encoder.matches("wrong-pw", "e")).thenReturn(false);
        User user = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(), UserStatus.ACTIVE);
        LocalDateTime now = LocalDateTime.now();
        assertThrows(AuthenticationFailedException.class,
                () -> service.authenticate(Optional.of(user), "wrong-pw", encoder, 3, Duration.ofMinutes(30), now));
        assertEquals(1, user.getFailedLoginCount());
        assertThrows(AuthenticationFailedException.class,
                () -> service.authenticate(Optional.of(user), "wrong-pw", encoder, 3, Duration.ofMinutes(30), now));
        assertEquals(2, user.getFailedLoginCount());
        assertThrows(AuthenticationFailedException.class,
                () -> service.authenticate(Optional.of(user), "wrong-pw", encoder, 3, Duration.ofMinutes(30), now));
        assertEquals(0, user.getFailedLoginCount());
        assertTrue(user.isLocked(now));
        assertThrows(AccountLockedException.class,
                () -> service.authenticate(Optional.of(user), "wrong-pw", encoder, 3, Duration.ofMinutes(30), now));
        TestIo.output("failedLoginCount", user.getFailedLoginCount());
        TestIo.output("locked", user.isLocked(now));
    }

    @Test
    void shouldResetFailureStateOnSuccessfulLogin() {
        when(encoder.matches("correct-pw", "e")).thenReturn(true);
        User user = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(), UserStatus.ACTIVE, 4,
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
        User inactiveUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.INACTIVE);
        TestIo.input("userStatus", inactiveUser.getStatus());
        TestIo.output("exception", InactiveUserException.class.getSimpleName());
        assertThrows(InactiveUserException.class, () -> service.ensureUserActive(inactiveUser));
    }

    @Test
    void ensureUserActiveShouldThrowWhenLocked() {
        User lockedUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.LOCKED);
        TestIo.input("userStatus", lockedUser.getStatus());
        TestIo.output("exception", InactiveUserException.class.getSimpleName());
        assertThrows(InactiveUserException.class, () -> service.ensureUserActive(lockedUser));
    }

    @Test
    void ensureUserActiveShouldThrowWhenDeleted() {
        User deletedUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.DELETED);
        TestIo.input("userStatus", deletedUser.getStatus());
        TestIo.output("exception", InactiveUserException.class.getSimpleName());
        assertThrows(InactiveUserException.class, () -> service.ensureUserActive(deletedUser));
    }

}
