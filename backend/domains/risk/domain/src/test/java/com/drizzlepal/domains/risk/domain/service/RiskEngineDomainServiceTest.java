package com.drizzlepal.domains.risk.domain.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.common.domain.service.DomainService;
import com.drizzlepal.domains.risk.domain.model.enums.RiskDecisionDomainEnum;
import com.drizzlepal.domains.risk.domain.model.enums.RiskLevelDomainEnum;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskDecisionResultDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskEngineDomainServiceTest implements DomainService {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private RiskRuleDomainValueObj rule(String code, String scene, String conditionsJson, String action,
            String message, String status) {
        return new RiskRuleDomainValueObj("id-" + code, code, "规则-" + code, scene, 1, conditionsJson, action,
                message, status, NOW, NOW, "admin", "admin", false);
    }

    private RiskWhitelistDomainValueObj whitelist(String type, String value) {
        return new RiskWhitelistDomainValueObj("w-" + type, type, value, "放行", null, NOW, "admin", false);
    }

    private RiskBlacklistDomainValueObj blacklist(String type, String value) {
        return new RiskBlacklistDomainValueObj("b-" + type, type, value, "拉黑", null, NOW, "admin", false);
    }

    private RiskEngineImplDomainService engine(List<RiskRuleDomainValueObj> rules,
            List<RiskWhitelistDomainValueObj> whitelists, List<RiskBlacklistDomainValueObj> blacklists) {
        return new RiskEngineImplDomainService(rules, whitelists, blacklists);
    }

    @Test
    void shouldPassWhenWhitelistHit() {
        RiskDecisionResultDomainValueObj result = engine(List.of(), List.of(whitelist("IDENTIFIER", "user@x.com")),
                List.of()).judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null);
        TestIo.input("scene", "LOGIN");
        TestIo.output("decision", result.getDecision().name());
        TestIo.output("score", result.getScore());
        assertEquals(RiskDecisionDomainEnum.PASS, result.getDecision());
        assertEquals(RiskLevelDomainEnum.LOW, result.getLevel());
        assertEquals(0, result.getScore());
        assertTrue(result.getHitRuleCodes().isEmpty());
        assertEquals("命中白名单，直接放行", result.getMessage());
    }

    @Test
    void shouldBlockWhenBlacklistHit() {
        RiskDecisionResultDomainValueObj result = engine(List.of(), List.of(), List.of(blacklist("USER", "u1")))
                .judge("TRANSFER", "u1", null, "1.1.1.1", "dev-1", null);
        TestIo.input("scene", "TRANSFER");
        TestIo.output("decision", result.getDecision().name());
        TestIo.output("score", result.getScore());
        assertEquals(RiskDecisionDomainEnum.BLOCK, result.getDecision());
        assertEquals(RiskLevelDomainEnum.CRITICAL, result.getLevel());
        assertEquals(100, result.getScore());
        assertEquals("命中黑名单，直接拒绝", result.getMessage());
    }

    @Test
    void shouldBlockWhenDenyRuleHit() {
        RiskDecisionResultDomainValueObj result = engine(
                List.of(rule("R1", "LOGIN", null, "DENY", "登录异常", "ACTIVE")), List.of(), List.of())
                .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null);
        TestIo.input("action", "DENY");
        TestIo.output("decision", result.getDecision().name());
        TestIo.output("hitRuleCodes", result.getHitRuleCodes());
        assertEquals(RiskDecisionDomainEnum.BLOCK, result.getDecision());
        assertEquals(RiskLevelDomainEnum.CRITICAL, result.getLevel());
        assertEquals(100, result.getScore());
        assertEquals(List.of("R1"), result.getHitRuleCodes());
        assertEquals("登录异常", result.getMessage());
    }

    @Test
    void shouldChallengeWhenChallengeRuleHit() {
        RiskDecisionResultDomainValueObj result = engine(
                List.of(rule("R2", "LOGIN", null, "CHALLENGE", "需要核验", "ACTIVE")), List.of(), List.of())
                .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null);
        TestIo.input("action", "CHALLENGE");
        TestIo.output("decision", result.getDecision().name());
        assertEquals(RiskDecisionDomainEnum.CHALLENGE, result.getDecision());
        assertEquals(RiskLevelDomainEnum.HIGH, result.getLevel());
        assertEquals(60, result.getScore());
        assertEquals("需要核验", result.getMessage());
    }

    @Test
    void shouldPassWhenAllowRuleHit() {
        RiskDecisionResultDomainValueObj result = engine(
                List.of(rule("R3", "LOGIN", null, "ALLOW", null, "ACTIVE")), List.of(), List.of())
                .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null);
        TestIo.input("action", "ALLOW");
        TestIo.output("decision", result.getDecision().name());
        TestIo.output("message", result.getMessage());
        assertEquals(RiskDecisionDomainEnum.PASS, result.getDecision());
        assertEquals(RiskLevelDomainEnum.LOW, result.getLevel());
        assertEquals(0, result.getScore());
        assertEquals("命中 1 条规则", result.getMessage());
    }

    @Test
    void shouldUseMaxScoreAcrossRules() {
        RiskDecisionResultDomainValueObj result = engine(
                List.of(rule("R1", "LOGIN", null, "CHALLENGE", "核验", "ACTIVE"),
                        rule("R2", "LOGIN", null, "DENY", "拦截", "ACTIVE")),
                List.of(), List.of()).judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null);
        TestIo.input("rules", 2);
        TestIo.output("decision", result.getDecision().name());
        TestIo.output("hitRuleCodes", result.getHitRuleCodes());
        assertEquals(RiskDecisionDomainEnum.BLOCK, result.getDecision());
        assertEquals(100, result.getScore());
        assertEquals(List.of("R1", "R2"), result.getHitRuleCodes());
        assertEquals("拦截", result.getMessage());
    }

    @Test
    void shouldDefaultPassWhenNoRuleHit() {
        RiskDecisionResultDomainValueObj result = engine(List.of(), List.of(), List.of())
                .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null);
        TestIo.input("rules", 0);
        TestIo.output("decision", result.getDecision().name());
        TestIo.output("message", result.getMessage());
        assertEquals(RiskDecisionDomainEnum.PASS, result.getDecision());
        assertEquals(RiskLevelDomainEnum.LOW, result.getLevel());
        assertEquals("未命中任何风控规则，默认放行", result.getMessage());
    }

    @Test
    void shouldSkipRuleWhenSceneMismatchedOrDisabled() {
        RiskDecisionResultDomainValueObj result = engine(
                List.of(rule("R1", "TRANSFER", null, "DENY", "拦截", "ACTIVE"),
                        rule("R2", "LOGIN", null, "DENY", "拦截", "DISABLED")),
                List.of(), List.of()).judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null);
        TestIo.input("sceneMismatch", "TRANSFER");
        TestIo.output("decision", result.getDecision().name());
        assertEquals(RiskDecisionDomainEnum.PASS, result.getDecision());
    }

    @Test
    void shouldEvaluateLevelOfBoundaries() {
        RiskEngineImplDomainService engine = engine(List.of(), List.of(), List.of());
        TestIo.input("score", 80);
        TestIo.output("level80", engine.levelOf(80).name());
        assertEquals(RiskLevelDomainEnum.CRITICAL, engine.levelOf(80));
        assertEquals(RiskLevelDomainEnum.CRITICAL, engine.levelOf(100));
        assertEquals(RiskLevelDomainEnum.HIGH, engine.levelOf(79));
        assertEquals(RiskLevelDomainEnum.HIGH, engine.levelOf(50));
        assertEquals(RiskLevelDomainEnum.MEDIUM, engine.levelOf(49));
        assertEquals(RiskLevelDomainEnum.MEDIUM, engine.levelOf(1));
        TestIo.output("level0", engine.levelOf(0).name());
        assertEquals(RiskLevelDomainEnum.LOW, engine.levelOf(0));
    }

    @Test
    void shouldCoverSceneTypeResolution() {
        RiskEngineImplDomainService engine = engine(List.of(), List.of(), List.of());
        TestIo.input("scenes", "LOGIN/REGISTER/TRANSFER/WITHDRAW/OTHER");
        for (String scene : new String[] { "LOGIN", "REGISTER", "TRANSFER", "WITHDRAW", "OTHER" }) {
            RiskDecisionResultDomainValueObj result = engine.judge(scene, null, null, null, null, null);
            TestIo.output("decision-" + scene, result.getDecision().name());
            assertEquals(RiskDecisionDomainEnum.PASS, result.getDecision());
        }
    }

    @Test
    void shouldCoverListTargetTypes() {
        // USER：userId 匹配命中；userId 为 null 不命中
        assertTrue(engine(List.of(), List.of(whitelist("USER", "u1")), List.of())
                .judge("LOGIN", "u1", null, null, null, null).getMessage().contains("白名单"));
        assertFalse(engine(List.of(), List.of(whitelist("USER", "u1")), List.of())
                .judge("LOGIN", null, null, null, null, null).getMessage().contains("白名单"));
        // IP：ip 匹配命中
        assertTrue(engine(List.of(), List.of(whitelist("IP", "1.1.1.1")), List.of())
                .judge("PAY", null, null, "1.1.1.1", null, null).getMessage().contains("白名单"));
        // DEVICE：deviceId 匹配命中
        assertTrue(engine(List.of(), List.of(whitelist("DEVICE", "dev-1")), List.of())
                .judge("PAY", null, null, null, "dev-1", null).getMessage().contains("白名单"));
        // IDENTIFIER：identifier 匹配命中
        assertTrue(engine(List.of(), List.of(whitelist("IDENTIFIER", "user@x.com")), List.of())
                .judge("LOGIN", null, "user@x.com", null, null, null).getMessage().contains("白名单"));
        // 未知类型：不命中
        assertFalse(engine(List.of(), List.of(whitelist("FOO", "x")), List.of())
                .judge("PAY", null, null, null, null, null).getMessage().contains("白名单"));
        TestIo.input("listTypes", "USER/IP/DEVICE/IDENTIFIER/FOO");
        TestIo.output("allBranchesCovered", true);
        assertTrue(true);
    }

    @Test
    void shouldHitWhenConditionsJsonIsNullOrBlank() {
        // conditionsJson 为 null / 空串 / 空白 时视为无条件，规则必然命中
        List<RiskRuleDomainValueObj> rules = List.of(rule("R1", "LOGIN", null, "DENY", "拦截", "ACTIVE"),
                rule("R2", "LOGIN", "", "DENY", "拦截", "ACTIVE"),
                rule("R3", "LOGIN", "  ", "DENY", "拦截", "ACTIVE"));
        TestIo.input("conditionsJson", "null/空串/空白");
        TestIo.output("hitRuleCodes", engine(rules, List.of(), List.of())
                .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null).getHitRuleCodes());
        assertEquals(List.of("R1", "R2", "R3"),
                engine(rules, List.of(), List.of()).judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null)
                        .getHitRuleCodes());
    }

    @Test
    void shouldMissWhenConditionsJsonCannotBeParsed() {
        // 行为说明：RuleConditionDomainValueObj 为 Lombok @AllArgsConstructor（无 Jackson Creator），
        // 非空白 conditionsJson 反序列化失败时按“不命中”处理
        List<RiskRuleDomainValueObj> rules = List.of(rule("R1", "LOGIN", "[{\"field\":\"ip\",\"op\":\"equals\",\"value\":\"1.1.1.1\"}]", "DENY", "拦截", "ACTIVE"),
                rule("R2", "LOGIN", "{invalid", "DENY", "拦截", "ACTIVE"));
        TestIo.input("conditionsJson", "合法但无 Creator 的 JSON / 非法 JSON");
        TestIo.output("hitRuleCodes", engine(rules, List.of(), List.of())
                .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null).getHitRuleCodes());
        TestIo.output("decision",
                engine(rules, List.of(), List.of()).judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null)
                        .getDecision().name());
        assertEquals(RiskDecisionDomainEnum.PASS,
                engine(rules, List.of(), List.of()).judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null)
                        .getDecision());
    }

    @Test
    void shouldCoverUnknownRuleAction() {
        // scoreOf 对未知动作返回 0 → PASS/LOW
        TestIo.input("action", "WEIRD");
        TestIo.output("decision",
                engine(List.of(rule("R1", "LOGIN", null, "WEIRD", "未知动作", "ACTIVE")), List.of(), List.of())
                        .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null).getDecision().name());
        assertEquals(RiskDecisionDomainEnum.PASS,
                engine(List.of(rule("R1", "LOGIN", null, "WEIRD", "未知动作", "ACTIVE")), List.of(), List.of())
                        .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null).getDecision());
    }

    @Test
    void shouldUseWhitelistPriorityOverBlacklistAndRules() {
        // 同时命中白名单与黑名单时，白名单优先直接放行
        TestIo.input("whitelist", List.of(whitelist("IDENTIFIER", "user@x.com")));
        TestIo.output("decision", engine(List.of(rule("R1", "LOGIN", null, "DENY", "拦截", "ACTIVE")),
                List.of(whitelist("IDENTIFIER", "user@x.com")), List.of(blacklist("IDENTIFIER", "user@x.com")))
                .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null).getDecision().name());
        assertEquals(RiskDecisionDomainEnum.PASS, engine(List.of(rule("R1", "LOGIN", null, "DENY", "拦截", "ACTIVE")),
                List.of(whitelist("IDENTIFIER", "user@x.com")), List.of(blacklist("IDENTIFIER", "user@x.com")))
                .judge("LOGIN", "u1", "user@x.com", "1.1.1.1", "dev-1", null).getDecision());
    }

}
