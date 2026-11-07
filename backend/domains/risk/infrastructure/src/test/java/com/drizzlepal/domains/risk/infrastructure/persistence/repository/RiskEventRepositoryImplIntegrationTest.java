package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepositoryDomainRepository;
import com.drizzlepal.domains.risk.infrastructure.AbstractRiskIntegrationTest;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 风险事件仓储集成测试：保存/分页/按等级决策统计/过期删除往返。
 */
class RiskEventRepositoryImplIntegrationTest extends AbstractRiskIntegrationTest {

    private static final LocalDateTime NOW = LocalDateTime.now();

    @Autowired
    private RiskEventRepositoryDomainRepository eventRepository;

    @BeforeEach
    void cleanUp() {
        // 删除所有已发生的事件（occurredAt 均在 LocalDateTime.MIN 之后）
        eventRepository.deleteOccurredBefore(LocalDateTime.now().plusYears(100));
    }

    @Test
    void saveAndFindById_shouldRoundTrip() {
        TestIo.input("event.traceId", "tr-event-001");
        RiskEventDomainValueObj event = new RiskEventDomainValueObj("e1", "LOGIN", "tr-event-001", "u1", "user1",
                "10.0.0.1", "dev1", 60, "HIGH", "CHALLENGE", "[\"RULE-LOGIN-001\"]", "命中登录风控规则", NOW, NOW, "admin");
        eventRepository.save(event);

        RiskEventDomainValueObj found = eventRepository.findById("e1").orElseThrow();

        TestIo.output("found.traceId", found.getTraceId());
        TestIo.output("found.decision", found.getDecision());
        assertEquals("tr-event-001", found.getTraceId());
        assertEquals("CHALLENGE", found.getDecision());
        assertEquals(60, found.getRiskScore());
        assertTrue(found.getId() != null && !found.getId().isBlank());
    }

    @Test
    void page_shouldFilterBySceneAndLevel() {
        TestIo.input("page.scene", "TRANSFER");
        eventRepository.save(new RiskEventDomainValueObj("e2", "TRANSFER", "tr-2", "u2", "user2", "10.0.0.2", "dev2",
                100, "CRITICAL", "BLOCK", "[\"RULE-TRANSFER-001\"]", "命中转账拒绝规则", NOW, NOW, "admin"));
        eventRepository.save(new RiskEventDomainValueObj("e3", "TRANSFER", "tr-3", "u3", "user3", "10.0.0.3", "dev3",
                30, "MEDIUM", "PASS", "[]", "未命中规则", NOW, NOW, "admin"));
        eventRepository.save(new RiskEventDomainValueObj("e4", "LOGIN", "tr-4", "u4", "user4", "10.0.0.4", "dev4", 10,
                "LOW", "PASS", "[]", "未命中规则", NOW, NOW, "admin"));

        PageResult<RiskEventDomainValueObj> transferPage = eventRepository.page(
                new RiskEventQueryDomainValueObj(1, 20, null, null, "TRANSFER", null, null, null, null, null, null));
        PageResult<RiskEventDomainValueObj> criticalPage = eventRepository.page(
                new RiskEventQueryDomainValueObj(1, 20, null, null, null, "CRITICAL", null, null, null, null, null));

        TestIo.output("transferPage.total", transferPage.getTotal());
        TestIo.output("criticalPage.total", criticalPage.getTotal());
        assertEquals(2, transferPage.getTotal());
        assertEquals(1, criticalPage.getTotal());
    }

    @Test
    void findByTraceId_shouldReturnEvents() {
        TestIo.input("traceId", "tr-shared");
        eventRepository.save(new RiskEventDomainValueObj("e5", "LOGIN", "tr-shared", "u5", "user5", "10.0.0.5", "dev5",
                0, "LOW", "PASS", "[]", "放行", NOW, NOW, "admin"));
        eventRepository.save(new RiskEventDomainValueObj("e6", "REGISTER", "tr-shared", "u6", "user6", "10.0.0.6",
                "dev6", 80, "CRITICAL", "BLOCK", "[\"RULE-REGISTER-001\"]", "阻断注册", NOW, NOW, "admin"));

        List<RiskEventDomainValueObj> events = eventRepository.findByTraceId("tr-shared");

        TestIo.output("events.size", events.size());
        assertEquals(2, events.size());
    }

    @Test
    void countByLevelSince_shouldAggregateByLevel() {
        TestIo.input("count.levels", "CRITICAL,HIGH");
        eventRepository.save(new RiskEventDomainValueObj("e7", "LOGIN", "tr-7", "u7", "user7", "10.0.0.7", "dev7", 100,
                "CRITICAL", "BLOCK", "[]", "拒绝", NOW, NOW, "admin"));
        eventRepository.save(new RiskEventDomainValueObj("e8", "LOGIN", "tr-8", "u8", "user8", "10.0.0.8", "dev8", 60,
                "HIGH", "CHALLENGE", "[]", "挑战", NOW, NOW, "admin"));
        eventRepository.save(new RiskEventDomainValueObj("e9", "LOGIN", "tr-9", "u9", "user9", "10.0.0.9", "dev9", 10,
                "LOW", "PASS", "[]", "放行", NOW, NOW, "admin"));

        Map<String, Long> counts = eventRepository.countByLevelSince(NOW.minusHours(1));

        TestIo.output("counts.CRITICAL", counts.get("CRITICAL"));
        TestIo.output("counts.HIGH", counts.get("HIGH"));
        assertEquals(1, counts.get("CRITICAL"));
        assertEquals(1, counts.get("HIGH"));
    }

    @Test
    void deleteOccurredBefore_shouldRemoveExpiredEvents() {
        TestIo.input("delete.count", 1);
        eventRepository.save(new RiskEventDomainValueObj("e10", "LOGIN", "tr-10", "u10", "user10", "10.0.0.10", "dev10",
                0, "LOW", "PASS", "[]", "旧事件", LocalDateTime.now().minusDays(120), NOW, "admin"));

        long deleted = eventRepository.deleteOccurredBefore(LocalDateTime.now().minusDays(100));

        TestIo.output("deleted", deleted);
        assertEquals(1, deleted);
        assertTrue(eventRepository.findByTraceId("tr-10").isEmpty());
    }

}
