package com.drizzlepal.domains.risk.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskRuleDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAllArgsAndReturnGetters() {
        RiskRuleDomainValueObj rule = new RiskRuleDomainValueObj("id1", "R1", "单 IP 高频登录", "LOGIN", 10,
                "[{\"field\":\"ip\",\"op\":\"equals\",\"value\":\"1.1.1.1\"}]", "DENY", "登录异常", "ACTIVE",
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 0, 0), "admin", "admin", false);
        TestIo.input("code", "R1");
        TestIo.output("scene", rule.getScene());
        assertEquals("id1", rule.getId());
        assertEquals("R1", rule.getCode());
        assertEquals("单 IP 高频登录", rule.getName());
        assertEquals("LOGIN", rule.getScene());
        assertEquals(10, rule.getPriority());
        assertTrue(rule.getConditionsJson().contains("equals"));
        assertEquals("DENY", rule.getAction());
        assertEquals("登录异常", rule.getMessage());
        assertEquals("ACTIVE", rule.getStatus());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), rule.getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 0), rule.getUpdatedAt());
        assertEquals("admin", rule.getCreatedBy());
        assertEquals("admin", rule.getUpdatedBy());
        assertFalse(rule.isDeleted());
    }

    @Test
    void shouldSupportLombokEqualsHashCodeAndToString() {
        RiskRuleDomainValueObj rule = new RiskRuleDomainValueObj("id1", "R1", "规则", "LOGIN", 1, null, "DENY", "m",
                "ACTIVE", LocalDateTime.of(2026, 1, 1, 0, 0), null, "admin", null, false);
        RiskRuleDomainValueObj same = new RiskRuleDomainValueObj("id1", "R1", "规则", "LOGIN", 1, null, "DENY", "m",
                "ACTIVE", LocalDateTime.of(2026, 1, 1, 0, 0), null, "admin", null, false);
        RiskRuleDomainValueObj diff = new RiskRuleDomainValueObj("id2", "R1", "规则", "LOGIN", 1, null, "DENY", "m",
                "ACTIVE", LocalDateTime.of(2026, 1, 1, 0, 0), null, "admin", null, false);
        TestIo.input("code", "R1");
        TestIo.output("equalsSame", rule.equals(same));
        assertEquals(rule, same);
        assertEquals(rule.hashCode(), same.hashCode());
        assertNotEquals(rule, diff);
        assertTrue(rule.equals(rule));
        assertFalse(rule.equals(null));
        assertFalse(rule.equals("x"));
        assertNotNull(rule.toString());
    }

}
