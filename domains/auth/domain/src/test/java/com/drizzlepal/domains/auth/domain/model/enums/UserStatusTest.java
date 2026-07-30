package com.drizzlepal.domains.auth.domain.model.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserStatusTest {

    @Test
    void shouldHaveFourEnumConstants() {
        UserStatus[] values = UserStatus.values();
        assertEquals(4, values.length);
    }

    @Test
    void shouldResolveActiveByValueOf() {
        assertEquals(UserStatus.ACTIVE, UserStatus.valueOf("ACTIVE"));
    }

    @Test
    void shouldResolveInactiveByValueOf() {
        assertEquals(UserStatus.INACTIVE, UserStatus.valueOf("INACTIVE"));
    }

    @Test
    void shouldResolveLockedByValueOf() {
        assertEquals(UserStatus.LOCKED, UserStatus.valueOf("LOCKED"));
    }

    @Test
    void shouldResolveDeletedByValueOf() {
        assertEquals(UserStatus.DELETED, UserStatus.valueOf("DELETED"));
    }

}
