package com.drizzlepal.domains.auth.domain.service;

import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedException;
import com.drizzlepal.domains.auth.domain.exception.InactiveUserException;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthDomainServiceTest {

    private final PasswordEncoder encoder = mock(PasswordEncoder.class);

    private final AuthDomainService service = new AuthDomainService();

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
        User result = service.authenticate(Optional.of(activeUser), "correct-pw", encoder);
        assertEquals(activeUser, result);
    }

    @Test
    void shouldThrowWhenUserIsAbsent() {
        AuthenticationFailedException ex = assertThrows(AuthenticationFailedException.class,
                () -> service.authenticate(Optional.empty(), "any-pw", encoder));
        assertEquals("用户名或密码错误", ex.getMessage());
    }

    @Test
    void shouldThrowWhenUserIsInactive() {
        User inactiveUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.INACTIVE);
        assertThrows(InactiveUserException.class, () -> service.authenticate(Optional.of(inactiveUser), "pw", encoder));
    }

    @Test
    void shouldThrowWhenUserIsLocked() {
        User lockedUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.LOCKED);
        assertThrows(InactiveUserException.class, () -> service.authenticate(Optional.of(lockedUser), "pw", encoder));
    }

    @Test
    void shouldThrowWhenUserIsDeleted() {
        User deletedUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.DELETED);
        assertThrows(InactiveUserException.class, () -> service.authenticate(Optional.of(deletedUser), "pw", encoder));
    }

    @Test
    void shouldThrowWhenPasswordDoesNotMatch() {
        when(encoder.matches("wrong-pw", "encoded-pw")).thenReturn(false);
        AuthenticationFailedException ex = assertThrows(AuthenticationFailedException.class,
                () -> service.authenticate(Optional.of(activeUser), "wrong-pw", encoder));
        assertEquals("用户名或密码错误", ex.getMessage());
    }

    @Test
    void ensureUserActiveShouldPassWhenActive() {
        assertDoesNotThrow(() -> service.ensureUserActive(activeUser));
    }

    @Test
    void ensureUserActiveShouldThrowWhenInactive() {
        User inactiveUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.INACTIVE);
        assertThrows(InactiveUserException.class, () -> service.ensureUserActive(inactiveUser));
    }

    @Test
    void ensureUserActiveShouldThrowWhenLocked() {
        User lockedUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.LOCKED);
        assertThrows(InactiveUserException.class, () -> service.ensureUserActive(lockedUser));
    }

    @Test
    void ensureUserActiveShouldThrowWhenDeleted() {
        User deletedUser = new User(new UserId("u1"), "u", new Password("e"), "e@m.com", "138", Set.of(),
                UserStatus.DELETED);
        assertThrows(InactiveUserException.class, () -> service.ensureUserActive(deletedUser));
    }

}
