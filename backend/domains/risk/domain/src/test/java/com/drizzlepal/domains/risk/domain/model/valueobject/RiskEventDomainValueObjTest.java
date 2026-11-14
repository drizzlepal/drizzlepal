package com.drizzlepal.domains.risk.domain.model.valueobject;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;
import com.drizzlepal.domains.risk.domain.model.enums.RiskDecisionDomainEnum;
import com.drizzlepal.domains.risk.domain.model.enums.RiskLevelDomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskEventDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAllArgsAndReturnGetters() {
        RiskEventDomainValueObj event = new RiskEventDomainValueObj("e1", "LOGIN", "trace-1", "u1", "user@x.com",
                "1.1.1.1", "dev-1", 80, "CRITICAL", "BLOCK", "[\"R1\"]", "登录异常",
                LocalDateTime.of(2026, 1, 1, 12, 0), LocalDateTime.of(2026, 1, 1, 12, 1), "admin");
        TestIo.input("id", "e1");
        TestIo.output("decision", event.getDecision());
        assertEquals("e1", event.getId());
        assertEquals("LOGIN", event.getScene());
        assertEquals("trace-1", event.getTraceId());
        assertEquals("u1", event.getUserId());
        assertEquals("user@x.com", event.getIdentifier());
        assertEquals("1.1.1.1", event.getIp());
        assertEquals("dev-1", event.getDeviceId());
        assertEquals(80, event.getRiskScore());
        assertEquals("CRITICAL", event.getRiskLevel());
        assertEquals("BLOCK", event.getDecision());
        assertEquals("[\"R1\"]", event.getHitRuleCodesJson());
        assertEquals("登录异常", event.getMessage());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), event.getOccurredAt());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 1), event.getCreatedAt());
        assertEquals("admin", event.getCreatedBy());
    }

    @Test
    void shouldSupportLombokEqualsHashCodeAndToString() {
        RiskEventDomainValueObj event = new RiskEventDomainValueObj("e1", "LOGIN", "t", "u1", null, null, null, 0, "LOW",
                "PASS", null, null, LocalDateTime.of(2026, 1, 1, 0, 0), null, null);
        RiskEventDomainValueObj same = new RiskEventDomainValueObj("e1", "LOGIN", "t", "u1", null, null, null, 0, "LOW",
                "PASS", null, null, LocalDateTime.of(2026, 1, 1, 0, 0), null, null);
        RiskEventDomainValueObj diff = new RiskEventDomainValueObj("e2", "LOGIN", "t", "u1", null, null, null, 0, "LOW",
                "PASS", null, null, LocalDateTime.of(2026, 1, 1, 0, 0), null, null);
        TestIo.input("id", "e1");
        TestIo.output("equalsSame", event.equals(same));
        assertEquals(event, same);
        assertEquals(event.hashCode(), same.hashCode());
        assertNotEquals(event, diff);
        assertTrue(event.equals(event));
        assertFalse(event.equals(null));
        assertFalse(event.equals("x"));
        assertNotNull(event.toString());
    }

    @Test
    void shouldConstructDecisionResult() {
        RiskDecisionResultDomainValueObj result = new RiskDecisionResultDomainValueObj(RiskDecisionDomainEnum.BLOCK,
                RiskLevelDomainEnum.CRITICAL, 100, List.of("R1"), "命中黑名单");
        TestIo.input("decision", "BLOCK");
        TestIo.output("score", result.getScore());
        assertEquals(RiskDecisionDomainEnum.BLOCK, result.getDecision());
        assertEquals(RiskLevelDomainEnum.CRITICAL, result.getLevel());
        assertEquals(100, result.getScore());
        assertEquals(List.of("R1"), result.getHitRuleCodes());
        assertEquals("命中黑名单", result.getMessage());
        assertNotNull(result.toString());
    }

    @Test
    void shouldConstructScoreProfile() {
        RiskScoreProfileDomainValueObj profile = new RiskScoreProfileDomainValueObj("p1", "USER", "u1", 60, "HIGH",
                LocalDateTime.of(2026, 1, 1, 0, 0), "admin");
        TestIo.input("id", "p1");
        TestIo.output("score", profile.getScore());
        assertEquals("p1", profile.getId());
        assertEquals("USER", profile.getTargetType());
        assertEquals("u1", profile.getTargetId());
        assertEquals(60, profile.getScore());
        assertEquals("HIGH", profile.getLevel());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), profile.getUpdatedAt());
        assertEquals("admin", profile.getUpdatedBy());
        assertNotNull(profile.toString());
    }

    @Test
    void shouldConstructRuleActionAndCondition() {
        RuleActionDomainValueObj action = new RuleActionDomainValueObj("DENY", "登录异常");
        TestIo.input("action", "DENY");
        TestIo.output("message", action.getMessage());
        assertEquals("DENY", action.getAction());
        assertEquals("登录异常", action.getMessage());
        assertNotNull(action.toString());
        assertEquals(action, new RuleActionDomainValueObj("DENY", "登录异常"));

        RuleConditionDomainValueObj condition = new RuleConditionDomainValueObj("ip", "equals", "1.1.1.1");
        TestIo.input("field", "ip");
        TestIo.output("op", condition.getOp());
        assertEquals("ip", condition.getField());
        assertEquals("equals", condition.getOp());
        assertEquals("1.1.1.1", condition.getValue());
        assertNotNull(condition.toString());
        assertEquals(condition, new RuleConditionDomainValueObj("ip", "equals", "1.1.1.1"));
    }

}
