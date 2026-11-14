package com.drizzlepal.domains.risk.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskWhitelistTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        RiskWhitelistDomainValueObj whitelist = new RiskWhitelistDomainValueObj("w1", "USER", "u1", "内部账号",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        TestIo.input("id", "w1");
        TestIo.output("type", whitelist.getType());
        assertEquals("w1", whitelist.getId());
        assertEquals("USER", whitelist.getType());
        assertEquals("u1", whitelist.getValue());
        assertEquals("内部账号", whitelist.getReason());
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 0), whitelist.getExpiredAt());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), whitelist.getCreatedAt());
        assertEquals("admin", whitelist.getCreatedBy());
        assertFalse(whitelist.isDeleted());
    }

    @Test
    void shouldSupportLombokEqualsHashCodeAndToString() {
        RiskWhitelistDomainValueObj entry = new RiskWhitelistDomainValueObj("w1", "USER", "u1", "内部账号",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        RiskWhitelistDomainValueObj same = new RiskWhitelistDomainValueObj("w1", "USER", "u1", "内部账号",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        RiskWhitelistDomainValueObj diff = new RiskWhitelistDomainValueObj("w2", "USER", "u1", "内部账号",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        TestIo.input("id", "w1");
        TestIo.output("equalsSame", entry.equals(same));
        assertEquals(entry, same);
        assertEquals(entry.hashCode(), same.hashCode());
        assertNotEquals(entry, diff);
        assertTrue(entry.equals(entry));
        assertFalse(entry.equals(null));
        assertFalse(entry.equals("x"));
        assertNotNull(entry.toString());
    }

}
