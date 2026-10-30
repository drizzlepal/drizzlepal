package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class UserStatusTestDomainEnum implements DomainEnum  {

    @Test
    void shouldHaveFourEnumConstants() {
        UserStatusDomainEnum[] values = UserStatusDomainEnum.values();
        TestIo.output("count", values.length);
        assertEquals(4, values.length);
    }

    @Test
    void shouldResolveActiveByValueOf() {
        UserStatusDomainEnum status = UserStatusDomainEnum.valueOf("ACTIVE");
        TestIo.input("name", "ACTIVE");
        TestIo.output("status", status);
        assertEquals(UserStatusDomainEnum.ACTIVE, status);
    }

    @Test
    void shouldResolveInactiveByValueOf() {
        UserStatusDomainEnum status = UserStatusDomainEnum.valueOf("INACTIVE");
        TestIo.input("name", "INACTIVE");
        TestIo.output("status", status);
        assertEquals(UserStatusDomainEnum.INACTIVE, status);
    }

    @Test
    void shouldResolveLockedByValueOf() {
        UserStatusDomainEnum status = UserStatusDomainEnum.valueOf("LOCKED");
        TestIo.input("name", "LOCKED");
        TestIo.output("status", status);
        assertEquals(UserStatusDomainEnum.LOCKED, status);
    }

    @Test
    void shouldResolveDeletedByValueOf() {
        UserStatusDomainEnum status = UserStatusDomainEnum.valueOf("DELETED");
        TestIo.input("name", "DELETED");
        TestIo.output("status", status);
        assertEquals(UserStatusDomainEnum.DELETED, status);
    }

}
