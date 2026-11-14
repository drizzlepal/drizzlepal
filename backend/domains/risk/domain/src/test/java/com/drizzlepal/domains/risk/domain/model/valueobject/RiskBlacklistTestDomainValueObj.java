package com.drizzlepal.domains.risk.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskBlacklistTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        RiskBlacklistDomainValueObj blacklist = new RiskBlacklistDomainValueObj("b1", "IP", "1.1.1.1", "恶意攻击",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        TestIo.input("id", "b1");
        TestIo.output("type", blacklist.getType());
        assertEquals("b1", blacklist.getId());
        assertEquals("IP", blacklist.getType());
        assertEquals("1.1.1.1", blacklist.getValue());
        assertEquals("恶意攻击", blacklist.getReason());
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 0), blacklist.getExpiredAt());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), blacklist.getCreatedAt());
        assertEquals("admin", blacklist.getCreatedBy());
        assertFalse(blacklist.isDeleted());
    }

    @Test
    void shouldUpdateViaSetters() {
        RiskBlacklistDomainValueObj blacklist = new RiskBlacklistDomainValueObj("b1", "IP", "1.1.1.1", "原因", null,
                null, null, false);
        blacklist.setId("b2");
        blacklist.setType("USER");
        blacklist.setValue("u1");
        blacklist.setReason("新原因");
        blacklist.setExpiredAt(LocalDateTime.of(2026, 2, 1, 0, 0));
        blacklist.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        blacklist.setCreatedBy("ops");
        blacklist.setDeleted(true);
        TestIo.input("setId", "b2");
        TestIo.output("id", blacklist.getId());
        TestIo.output("type", blacklist.getType());
        TestIo.output("deleted", blacklist.isDeleted());
        assertEquals("b2", blacklist.getId());
        assertEquals("USER", blacklist.getType());
        assertEquals("u1", blacklist.getValue());
        assertEquals("新原因", blacklist.getReason());
        assertEquals(LocalDateTime.of(2026, 2, 1, 0, 0), blacklist.getExpiredAt());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), blacklist.getCreatedAt());
        assertEquals("ops", blacklist.getCreatedBy());
        assertTrue(blacklist.isDeleted());
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        RiskBlacklistDomainValueObj entry = new RiskBlacklistDomainValueObj("b1", "IP", "1.1.1.1", "原因",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        RiskBlacklistDomainValueObj same = new RiskBlacklistDomainValueObj("b1", "IP", "1.1.1.1", "原因",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        RiskBlacklistDomainValueObj diffDeleted = new RiskBlacklistDomainValueObj("b1", "IP", "1.1.1.1", "原因",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", true);
        RiskBlacklistDomainValueObj diffId = new RiskBlacklistDomainValueObj("b2", "IP", "1.1.1.1", "原因",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        RiskBlacklistDomainValueObj diffType = new RiskBlacklistDomainValueObj("b1", "USER", "1.1.1.1", "原因",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        RiskBlacklistDomainValueObj diffValue = new RiskBlacklistDomainValueObj("b1", "IP", "2.2.2.2", "原因",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        RiskBlacklistDomainValueObj diffReason = new RiskBlacklistDomainValueObj("b1", "IP", "1.1.1.1", "其他",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        RiskBlacklistDomainValueObj diffExpiredAt = new RiskBlacklistDomainValueObj("b1", "IP", "1.1.1.1", "原因",
                LocalDateTime.of(2026, 3, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "admin", false);
        RiskBlacklistDomainValueObj diffCreatedAt = new RiskBlacklistDomainValueObj("b1", "IP", "1.1.1.1", "原因",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 5, 1, 0, 0), "admin", false);
        RiskBlacklistDomainValueObj diffCreatedBy = new RiskBlacklistDomainValueObj("b1", "IP", "1.1.1.1", "原因",
                LocalDateTime.of(2026, 1, 2, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0), "ops", false);
        TestIo.input("entry", entry.toString());
        TestIo.output("equalsSame", entry.equals(same));
        assertEquals(entry, same);
        assertEquals(entry.hashCode(), same.hashCode());
        assertNotEquals(entry, diffDeleted);
        assertNotEquals(entry, diffId);
        assertNotEquals(entry, diffType);
        assertNotEquals(entry, diffValue);
        assertNotEquals(entry, diffReason);
        assertNotEquals(entry, diffExpiredAt);
        assertNotEquals(entry, diffCreatedAt);
        assertNotEquals(entry, diffCreatedBy);
        assertTrue(entry.equals(entry));
        assertFalse(entry.equals(null));
        assertFalse(entry.equals("x"));
        assertNotNull(entry.toString());
    }

}
