package com.drizzlepal.flink.risk;

import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import com.drizzlepal.flink.risk.model.RiskDecision;
import com.drizzlepal.flink.risk.model.RiskEvent;
import com.drizzlepal.flink.risk.scoring.RiskScorer;
import com.drizzlepal.flink.risk.support.TestConfigs;
import com.drizzlepal.flink.risk.support.TestEvents;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link RiskScorer} 单元测试：直接验证纯函数 {@code score(RiskEvent)} 的规则命中与动作合成。
 */
class RiskScorerTest {

    private RiskScorer scorer;

    @BeforeEach
    void setUp() {
        RiskEngineConfig config = TestConfigs.loadDefault();
        scorer = new RiskScorer(config);
    }

    @Test
    void largeAmountRequiresApproval() {
        RiskEvent event = TestEvents.transaction(TestEvents.USER, 20_000d, TestEvents.BASE_TS);
        RiskDecision decision = scorer.score(event);
        assertEquals(RiskDecision.ACTION_REQUIRE_APPROVAL, decision.getAction());
        assertEquals(45d, decision.getScore(), 1e-9d);
        assertTrue(decision.getReasons().stream().anyMatch(r -> r.startsWith("large_amount")));
        assertEquals(event.getEventId(), decision.getEventId());
        assertEquals(TestEvents.USER, decision.getUserId());
    }

    @Test
    void bruteForceAlertBlocks() {
        RiskEvent event = TestEvents.alertEvent("BRUTE_FORCE");
        RiskDecision decision = scorer.score(event);
        assertEquals(RiskDecision.ACTION_BLOCK, decision.getAction());
        assertTrue(decision.getScore() >= 60d);
        assertTrue(decision.getReasons().contains("cep:BRUTE_FORCE"));
    }

    @Test
    void maxFailuresAttributeLocksAccount() {
        RiskEvent event = TestEvents.login(RiskEvent.TYPE_LOGIN_FAIL, TestEvents.USER,
                TestEvents.IP, TestEvents.DEVICE, TestEvents.BASE_TS);
        event.getAttributes().put("login_fail_count_15m", "6");
        RiskDecision decision = scorer.score(event);
        assertEquals(RiskDecision.ACTION_BLOCK, decision.getAction());
        assertEquals(40d, decision.getScore(), 1e-9d);
        assertTrue(decision.getReasons().contains("max_failures:6"));
    }

    @Test
    void geoAnomalyRequiresMfa() {
        RiskEvent event = TestEvents.alertEvent("GEO_ANOMALY");
        RiskDecision decision = scorer.score(event);
        assertEquals(RiskDecision.ACTION_REQUIRE_MFA, decision.getAction());
        assertEquals(30d, decision.getScore(), 1e-9d);
        assertTrue(decision.getReasons().contains("geo_anomaly"));
    }

    @Test
    void deviceChangeRequiresMfa() {
        RiskEvent event = TestEvents.alertEvent("DEVICE_CHANGE");
        RiskDecision decision = scorer.score(event);
        assertEquals(RiskDecision.ACTION_REQUIRE_MFA, decision.getAction());
        assertEquals(25d, decision.getScore(), 1e-9d);
        assertTrue(decision.getReasons().contains("device_change"));
    }

    @Test
    void lowIpReputationBlocks() {
        RiskEvent event = TestEvents.login(RiskEvent.TYPE_LOGIN_SUCCESS, TestEvents.USER,
                TestEvents.IP, TestEvents.DEVICE, TestEvents.BASE_TS);
        event.getAttributes().put("reputation_score", "0.92");
        RiskDecision decision = scorer.score(event);
        assertEquals(RiskDecision.ACTION_BLOCK, decision.getAction());
        assertEquals(50d, decision.getScore(), 1e-9d);
    }

    @Test
    void plainLoginIsAllowed() {
        RiskEvent event = TestEvents.login(RiskEvent.TYPE_LOGIN_SUCCESS, TestEvents.USER,
                TestEvents.IP, TestEvents.DEVICE, TestEvents.BASE_TS);
        RiskDecision decision = scorer.score(event);
        assertEquals(RiskDecision.ACTION_ALLOW, decision.getAction());
        assertEquals(0d, decision.getScore(), 1e-9d);
        assertTrue(decision.getReasons().isEmpty());
    }

    @Test
    void combinedRulesPickStrictestActionAndClampScore() {
        RiskEvent event = TestEvents.transaction(TestEvents.USER, 50_000d, TestEvents.BASE_TS);
        event.addAlert("BRUTE_FORCE");
        event.addAlert("SESSION_HIJACK");
        RiskDecision decision = scorer.score(event);
        assertEquals(RiskDecision.ACTION_BLOCK, decision.getAction());
        assertEquals(100d, decision.getScore(), 1e-9d);
        assertEquals(3, decision.getReasons().size());
    }

    @Test
    void nullEventIsAllowed() {
        RiskDecision decision = scorer.score(null);
        assertEquals(RiskDecision.ACTION_ALLOW, decision.getAction());
        assertEquals(0d, decision.getScore(), 1e-9d);
    }
}
