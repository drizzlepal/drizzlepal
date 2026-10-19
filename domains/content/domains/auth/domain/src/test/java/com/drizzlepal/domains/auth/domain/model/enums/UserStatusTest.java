package com.drizzlepal.domains.auth.domain.model.enums;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class UserStatusTest {

    @Test
    void shouldHaveFourEnumConstants() {
        UserStatus[] values = UserStatus.values();
        TestIo.output("count", values.length);
        assertEquals(4, values.length);
    }

    @Test
    void shouldResolveActiveByValueOf() {
        UserStatus status = UserStatus.valueOf("ACTIVE");
        TestIo.input("name", "ACTIVE");
        TestIo.output("status", status);
        assertEquals(UserStatus.ACTIVE, status);
    }

    @Test
    void shouldResolveInactiveByValueOf() {
        UserStatus status = UserStatus.valueOf("INACTIVE");
        TestIo.input("name", "INACTIVE");
        TestIo.output("status", status);
        assertEquals(UserStatus.INACTIVE, status);
    }

    @Test
    void shouldResolveLockedByValueOf() {
        UserStatus status = UserStatus.valueOf("LOCKED");
        TestIo.input("name", "LOCKED");
        TestIo.output("status", status);
        assertEquals(UserStatus.LOCKED, status);
    }

    @Test
    void shouldResolveDeletedByValueOf() {
        UserStatus status = UserStatus.valueOf("DELETED");
        TestIo.input("name", "DELETED");
        TestIo.output("status", status);
        assertEquals(UserStatus.DELETED, status);
    }

}
