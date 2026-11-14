package com.drizzlepal.domains.risk.application.service;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.domain.model.enums.RiskDecisionDomainEnum;
import com.drizzlepal.domains.risk.domain.model.enums.RiskLevelDomainEnum;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskDecisionResultDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngineDomainService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 风险判定服务单测：白名单优先、黑名单次优先、规则命中、默认放行。 */
class RiskJudgeAppServiceImplDomainServiceTest implements com.drizzlepal.domains.common.domain.service.DomainService {

    private RiskEngineDomainService riskEngine;

    private RiskEventRepositoryDomainRepository eventRepository;

    private RiskJudgeAppService service;

    @BeforeEach
    void setUp() {
        riskEngine = mock(RiskEngineDomainService.class);
        eventRepository = mock(RiskEventRepositoryDomainRepository.class);
        service = new RiskJudgeAppServiceImpl(riskEngine, eventRepository);
    }

    @Test
    void judge_shouldPassWhenWhitelistHit() {
        RiskDecisionResultDomainValueObj result = new RiskDecisionResultDomainValueObj(
                RiskDecisionDomainEnum.PASS, RiskLevelDomainEnum.LOW, 0, List.of(), "命中白名单，直接放行");
        when(riskEngine.judge("LOGIN", "user-1", "id-1", "1.1.1.1", "device-1", (String) null)).thenReturn(result);

        TestIo.input("scene", "LOGIN");
        TestIo.input("userId", "user-1");
        TestIo.output("decision", result.getDecision());
        RiskDecisionResultDomainValueObj decision = service.judge("LOGIN", "user-1", "id-1", "1.1.1.1", "device-1",
                "trace-1", (String) null);

        assertEquals(RiskDecisionDomainEnum.PASS, decision.getDecision());
        assertEquals("命中白名单，直接放行", decision.getMessage());
        Mockito.verify(eventRepository).save(any(RiskEventDomainValueObj.class));
    }

    @Test
    void judge_shouldBlockWhenBlacklistHit() {
        RiskDecisionResultDomainValueObj result = new RiskDecisionResultDomainValueObj(
                RiskDecisionDomainEnum.BLOCK, RiskLevelDomainEnum.CRITICAL, 100, List.of(), "命中黑名单，直接拒绝");
        when(riskEngine.judge("TRANSFER", "user-2", "id-2", "2.2.2.2", "device-2", "{}")).thenReturn(result);

        TestIo.input("scene", "TRANSFER");
        TestIo.input("userId", "user-2");
        TestIo.output("decision", result.getDecision());
        RiskDecisionResultDomainValueObj decision = service.judge("TRANSFER", "user-2", "id-2", "2.2.2.2", "device-2",
                "trace-2", "{}");

        assertEquals(RiskDecisionDomainEnum.BLOCK, decision.getDecision());
        assertEquals(100, decision.getScore());
        Mockito.verify(eventRepository).save(any(RiskEventDomainValueObj.class));
    }

    @Test
    void judge_shouldBlockWhenRuleDeny() {
        RiskDecisionResultDomainValueObj result = new RiskDecisionResultDomainValueObj(
                RiskDecisionDomainEnum.BLOCK, RiskLevelDomainEnum.CRITICAL, 100, List.of("rule-deny"), "拒绝交易");
        when(riskEngine.judge("TRANSFER", "user-3", "id-3", "3.3.3.3", "device-3", (String) null)).thenReturn(result);

        TestIo.input("scene", "TRANSFER");
        TestIo.input("hitRuleCodes", List.of("rule-deny"));
        TestIo.output("score", result.getScore());
        RiskDecisionResultDomainValueObj decision = service.judge("TRANSFER", "user-3", "id-3", "3.3.3.3", "device-3",
                "trace-3", (String) null);

        assertEquals(RiskDecisionDomainEnum.BLOCK, decision.getDecision());
        assertEquals(100, decision.getScore());
        assertEquals(List.of("rule-deny"), decision.getHitRuleCodes());
    }

    @Test
    void judge_shouldChallengeWhenRuleChallenge() {
        RiskDecisionResultDomainValueObj result = new RiskDecisionResultDomainValueObj(
                RiskDecisionDomainEnum.CHALLENGE, RiskLevelDomainEnum.HIGH, 60, List.of("rule-challenge"), "待核验");
        when(riskEngine.judge("WITHDRAW", "user-4", "id-4", "4.4.4.4", "device-4", "{}")).thenReturn(result);

        TestIo.input("scene", "WITHDRAW");
        TestIo.input("hitRuleCodes", List.of("rule-challenge"));
        TestIo.output("level", result.getLevel());
        RiskDecisionResultDomainValueObj decision = service.judge("WITHDRAW", "user-4", "id-4", "4.4.4.4", "device-4",
                "trace-4", "{}");

        assertEquals(RiskDecisionDomainEnum.CHALLENGE, decision.getDecision());
        assertEquals(RiskLevelDomainEnum.HIGH, decision.getLevel());
        assertEquals(60, decision.getScore());
    }

    @Test
    void judge_shouldPassWhenNoRuleMatch() {
        RiskDecisionResultDomainValueObj result = new RiskDecisionResultDomainValueObj(
                RiskDecisionDomainEnum.PASS, RiskLevelDomainEnum.LOW, 0, List.of(), "未命中任何风控规则，默认放行");
        when(riskEngine.judge("REGISTER", "user-5", "id-5", "5.5.5.5", "device-5", (String) null)).thenReturn(result);

        TestIo.input("scene", "REGISTER");
        TestIo.output("score", result.getScore());
        RiskDecisionResultDomainValueObj decision = service.judge("REGISTER", "user-5", "id-5", "5.5.5.5", "device-5",
                "trace-5", (String) null);

        assertEquals(RiskDecisionDomainEnum.PASS, decision.getDecision());
        assertEquals(0, decision.getScore());
        assertTrue(decision.getHitRuleCodes().isEmpty());
        assertNotNull(decision.getMessage());
    }

}
