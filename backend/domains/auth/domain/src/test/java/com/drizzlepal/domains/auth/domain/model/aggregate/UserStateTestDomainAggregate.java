package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.time.LocalDateTime;
import java.time.Duration;

import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserStateTestDomainAggregate implements DomainAggregate {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private UserDomainAggregate newUser(UserStatusDomainEnum status) {
        return new UserDomainAggregate(new UserIdDomainValueObj("user-1"), "testuser",
                new PasswordDomainValueObj("encoded"), "test@example.com", "13800138000",
                java.util.Set.of(new RoleIdDomainValueObj("role-1")), status);
    }

    @Test
    void shouldSupportFullConstructorWithLockoutState() {
        UserDomainAggregate user = new UserDomainAggregate(new UserIdDomainValueObj("user-1"), "testuser",
                new PasswordDomainValueObj("encoded"), "test@example.com", "13800138000",
                java.util.Set.of(new RoleIdDomainValueObj("role-1")), UserStatusDomainEnum.LOCKED, 1, NOW.plusHours(1));
        TestIo.input("failedLoginCount", 1);
        TestIo.output("failedLoginCount", user.getFailedLoginCount());
        TestIo.output("lockoutUntil", user.getLockoutUntil());
        assertEquals(1, user.getFailedLoginCount());
        assertEquals(NOW.plusHours(1), user.getLockoutUntil());
        assertTrue(user.isLocked(NOW));
        assertFalse(user.isLocked(NOW.plusHours(2)));
    }

    @Test
    void shouldActivateFromInactive() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.INACTIVE);
        user.activate();
        TestIo.input("from", "INACTIVE");
        TestIo.output("status", user.getStatus().name());
        assertEquals(UserStatusDomainEnum.ACTIVE, user.getStatus());
    }

    @Test
    void shouldThrowWhenActivateNonInactiveUser() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.ACTIVE);
        IllegalStateTransitionException ex = assertThrows(IllegalStateTransitionException.class, user::activate);
        TestIo.input("from", "ACTIVE");
        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("启用"));
    }

    @Test
    void shouldDeactivateFromActiveOrLocked() {
        UserDomainAggregate active = newUser(UserStatusDomainEnum.ACTIVE);
        active.deactivate();
        TestIo.input("from", "ACTIVE");
        TestIo.output("statusActive", active.getStatus().name());
        assertEquals(UserStatusDomainEnum.INACTIVE, active.getStatus());

        UserDomainAggregate locked = newUser(UserStatusDomainEnum.LOCKED);
        locked.deactivate();
        TestIo.input("from", "LOCKED");
        TestIo.output("statusLocked", locked.getStatus().name());
        assertEquals(UserStatusDomainEnum.INACTIVE, locked.getStatus());
    }

    @Test
    void shouldThrowWhenDeactivateInactiveUser() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.INACTIVE);
        IllegalStateTransitionException ex = assertThrows(IllegalStateTransitionException.class, user::deactivate);
        TestIo.input("from", "INACTIVE");
        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("停用"));
    }

    @Test
    void shouldLockAndUnlockUser() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.ACTIVE);
        user.lock();
        TestIo.input("action", "lock");
        TestIo.output("statusLocked", user.getStatus().name());
        assertEquals(UserStatusDomainEnum.LOCKED, user.getStatus());
        user.unlock();
        TestIo.input("action", "unlock");
        TestIo.output("statusUnlocked", user.getStatus().name());
        assertEquals(UserStatusDomainEnum.ACTIVE, user.getStatus());
    }

    @Test
    void shouldThrowWhenLockNonActiveUser() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.INACTIVE);
        IllegalStateTransitionException ex = assertThrows(IllegalStateTransitionException.class, user::lock);
        TestIo.input("from", "INACTIVE");
        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("锁定"));
    }

    @Test
    void shouldThrowWhenUnlockNonLockedUser() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.ACTIVE);
        IllegalStateTransitionException ex = assertThrows(IllegalStateTransitionException.class, user::unlock);
        TestIo.input("from", "ACTIVE");
        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("解锁"));
    }

    @Test
    void shouldRecordLoginFailureAndLockAtThreshold() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.ACTIVE);
        user.recordLoginFailure(3, Duration.ofMinutes(15), NOW);
        user.recordLoginFailure(3, Duration.ofMinutes(15), NOW);
        TestIo.input("failedCount", 2);
        TestIo.output("failedLoginCount", user.getFailedLoginCount());
        assertNull(user.getLockoutUntil());

        user.recordLoginFailure(3, Duration.ofMinutes(15), NOW);
        TestIo.input("failedCount", 3);
        TestIo.output("lockoutUntil", user.getLockoutUntil());
        assertEquals(0, user.getFailedLoginCount());
        assertEquals(NOW.plusMinutes(15), user.getLockoutUntil());
        assertTrue(user.isLocked(NOW));
    }

    @Test
    void shouldNotLockWhenMaxAttemptsNotPositive() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.ACTIVE);
        user.recordLoginFailure(0, Duration.ofMinutes(15), NOW);
        user.recordLoginFailure(-1, Duration.ofMinutes(15), NOW);
        TestIo.input("maxAttempts", 0);
        TestIo.output("failedLoginCount", user.getFailedLoginCount());
        assertNull(user.getLockoutUntil());
        assertEquals(2, user.getFailedLoginCount());
    }

    @Test
    void shouldResetLockStateOnLoginSuccess() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.ACTIVE);
        user.recordLoginFailure(1, Duration.ofMinutes(15), NOW);
        user.recordLoginSuccess();
        TestIo.input("action", "recordLoginSuccess");
        TestIo.output("failedLoginCount", user.getFailedLoginCount());
        assertEquals(0, user.getFailedLoginCount());
        assertNull(user.getLockoutUntil());
        assertFalse(user.isLocked(NOW));
    }

    @Test
    void shouldNotBeLockedWithoutLockoutUntil() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.ACTIVE);
        TestIo.input("lockoutUntil", "null");
        TestIo.output("isLocked", user.isLocked(NOW));
        assertFalse(user.isLocked(NOW));
    }

    @Test
    void shouldSetBuiltInFlag() {
        UserDomainAggregate user = newUser(UserStatusDomainEnum.ACTIVE);
        user.setBuiltIn(true);
        TestIo.input("builtIn", true);
        TestIo.output("isBuiltIn", user.isBuiltIn());
        assertTrue(user.isBuiltIn());
    }

}
