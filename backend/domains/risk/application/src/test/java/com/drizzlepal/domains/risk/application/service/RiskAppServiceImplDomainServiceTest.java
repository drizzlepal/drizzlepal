package com.drizzlepal.domains.risk.application.service;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.application.exception.RiskRuleDuplicateAppException;
import com.drizzlepal.domains.risk.application.exception.RiskRuleNotFoundAppException;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 风控规则管理服务单测：创建/更新/启用/禁用/删除/分页/详情/场景规则列表/统计。 */
class RiskAppServiceImplDomainServiceTest implements com.drizzlepal.domains.common.domain.service.DomainService {

    private RiskRuleRepositoryDomainRepository ruleRepository;

    private RiskAppService service;

    @BeforeEach
    void setUp() {
        ruleRepository = mock(RiskRuleRepositoryDomainRepository.class);
        service = new RiskAppServiceImpl(ruleRepository);
    }

    @Test
    void create_shouldThrowWhenCodeDuplicate() {
        when(ruleRepository.findByCode("RULE-001")).thenReturn(java.util.Optional.of(new RiskRuleDomainValueObj(
                "id-1", "RULE-001", "规则一", "LOGIN", 1, "{}", "DENY", "拒绝", "ACTIVE",
                LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false)));

        TestIo.input("code", "RULE-001");
        TestIo.output("exception", RiskRuleDuplicateAppException.class.getSimpleName());
        assertThrows(RiskRuleDuplicateAppException.class,
                () -> service.create("RULE-001", "规则一", "LOGIN", 1, "{}", "DENY", "拒绝", "admin"));
    }

    @Test
    void create_shouldCreateRule() {
        when(ruleRepository.findByCode("RULE-NEW")).thenReturn(java.util.Optional.empty());

        TestIo.input("code", "RULE-NEW");
        TestIo.output("scene", "LOGIN");
        RiskRuleDomainValueObj rule = service.create("RULE-NEW", "新规则", "LOGIN", 5, "{}", "ALLOW", "允许", "admin");

        assertEquals("RULE-NEW", rule.getCode());
        assertEquals("新规则", rule.getName());
        assertEquals("ACTIVE", rule.getStatus());
        assertNotNull(rule.getId());
        assertNotNull(rule.getCreatedAt());
        Mockito.verify(ruleRepository).save(any(RiskRuleDomainValueObj.class));
    }

    @Test
    void update_shouldThrowWhenNotFound() {
        when(ruleRepository.findById("missing-id")).thenReturn(java.util.Optional.empty());

        TestIo.input("id", "missing-id");
        TestIo.output("exception", RiskRuleNotFoundAppException.class.getSimpleName());
        assertThrows(RiskRuleNotFoundAppException.class,
                () -> service.update("missing-id", "名", "LOGIN", 1, "{}", "DENY", "消息", "admin"));
    }

    @Test
    void update_shouldUpdateRule() {
        RiskRuleDomainValueObj existing = new RiskRuleDomainValueObj("id-1", "RULE-001", "旧名", "LOGIN", 1, "{}",
                "DENY", "旧消息", "ACTIVE", LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false);
        when(ruleRepository.findById("id-1")).thenReturn(java.util.Optional.of(existing));

        TestIo.input("id", "id-1");
        TestIo.output("name", "新名");
        RiskRuleDomainValueObj updated = service.update("id-1", "新名", "TRANSFER", 3, "{\"a\":1}", "CHALLENGE",
                "新消息", "admin");

        assertEquals("新名", updated.getName());
        assertEquals("TRANSFER", updated.getScene());
        assertEquals(3, updated.getPriority());
        assertEquals("CHALLENGE", updated.getAction());
        Mockito.verify(ruleRepository).update(any(RiskRuleDomainValueObj.class));
    }

    @Test
    void enable_shouldThrowWhenNotFound() {
        when(ruleRepository.findById("missing-id")).thenReturn(java.util.Optional.empty());

        TestIo.input("id", "missing-id");
        TestIo.output("exception", RiskRuleNotFoundAppException.class.getSimpleName());
        assertThrows(RiskRuleNotFoundAppException.class, () -> service.enable("missing-id", "admin"));
    }

    @Test
    void enable_shouldEnableRule() {
        RiskRuleDomainValueObj existing = new RiskRuleDomainValueObj("id-1", "RULE-001", "名", "LOGIN", 1, "{}",
                "DENY", "消息", "INACTIVE", LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false);
        when(ruleRepository.findById("id-1")).thenReturn(java.util.Optional.of(existing));

        TestIo.input("id", "id-1");
        TestIo.output("status", "ACTIVE");
        service.enable("id-1", "admin");

        Mockito.verify(ruleRepository).update(any(RiskRuleDomainValueObj.class));
    }

    @Test
    void disable_shouldThrowWhenNotFound() {
        when(ruleRepository.findById("missing-id")).thenReturn(java.util.Optional.empty());

        TestIo.input("id", "missing-id");
        TestIo.output("exception", RiskRuleNotFoundAppException.class.getSimpleName());
        assertThrows(RiskRuleNotFoundAppException.class, () -> service.disable("missing-id", "admin"));
    }

    @Test
    void disable_shouldDisableRule() {
        RiskRuleDomainValueObj existing = new RiskRuleDomainValueObj("id-1", "RULE-001", "名", "LOGIN", 1, "{}",
                "DENY", "消息", "ACTIVE", LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false);
        when(ruleRepository.findById("id-1")).thenReturn(java.util.Optional.of(existing));

        TestIo.input("id", "id-1");
        TestIo.output("status", "INACTIVE");
        service.disable("id-1", "admin");

        Mockito.verify(ruleRepository).update(any(RiskRuleDomainValueObj.class));
    }

    @Test
    void delete_shouldThrowWhenNotFound() {
        when(ruleRepository.findById("missing-id")).thenReturn(java.util.Optional.empty());

        TestIo.input("id", "missing-id");
        TestIo.output("exception", RiskRuleNotFoundAppException.class.getSimpleName());
        assertThrows(RiskRuleNotFoundAppException.class, () -> service.delete("missing-id"));
    }

    @Test
    void delete_shouldDeleteRule() {
        when(ruleRepository.findById("id-1")).thenReturn(java.util.Optional.of(new RiskRuleDomainValueObj(
                "id-1", "RULE-001", "名", "LOGIN", 1, "{}", "DENY", "消息", "ACTIVE",
                LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false)));

        TestIo.input("id", "id-1");
        service.delete("id-1");
        TestIo.output("deleted", true);

        Mockito.verify(ruleRepository).delete("id-1");
    }

    @Test
    void page_shouldReturnRules() {
        RiskRuleDomainValueObj rule = new RiskRuleDomainValueObj("id-1", "RULE-001", "名", "LOGIN", 1, "{}",
                "DENY", "消息", "ACTIVE", LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false);
        PageResult<RiskRuleDomainValueObj> page = new PageResult<>(List.of(rule), 1, 1, 10);
        when(ruleRepository.page(any(RiskRuleQueryDomainValueObj.class))).thenReturn(page);

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.output("total", page.getTotal());
        PageResult<RiskRuleDomainValueObj> result = service.page(null, null, null, null, 1, 10);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
    }

    @Test
    void detail_shouldThrowWhenNotFound() {
        when(ruleRepository.findById("missing-id")).thenReturn(java.util.Optional.empty());

        TestIo.input("id", "missing-id");
        TestIo.output("exception", RiskRuleNotFoundAppException.class.getSimpleName());
        assertThrows(RiskRuleNotFoundAppException.class, () -> service.detail("missing-id"));
    }

    @Test
    void detail_shouldReturnRule() {
        RiskRuleDomainValueObj rule = new RiskRuleDomainValueObj("id-1", "RULE-001", "名", "LOGIN", 1, "{}",
                "DENY", "消息", "ACTIVE", LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false);
        when(ruleRepository.findById("id-1")).thenReturn(java.util.Optional.of(rule));

        TestIo.input("id", "id-1");
        TestIo.output("code", rule.getCode());
        RiskRuleDomainValueObj result = service.detail("id-1");

        assertEquals("RULE-001", result.getCode());
        assertEquals("名", result.getName());
    }

    @Test
    void listEnabledByScene_shouldReturnEnabledRules() {
        RiskRuleDomainValueObj rule1 = new RiskRuleDomainValueObj("id-1", "RULE-001", "名1", "LOGIN", 1, "{}",
                "DENY", "消息1", "ACTIVE", LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false);
        RiskRuleDomainValueObj rule2 = new RiskRuleDomainValueObj("id-2", "RULE-002", "名2", "LOGIN", 3, "{}",
                "ALLOW", "消息2", "ACTIVE", LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false);
        PageResult<RiskRuleDomainValueObj> page = new PageResult<>(List.of(rule1, rule2), 2, 1, 1000);
        when(ruleRepository.page(any(RiskRuleQueryDomainValueObj.class))).thenReturn(page);

        TestIo.input("scene", "LOGIN");
        TestIo.output("size", 2);
        List<RiskRuleDomainValueObj> rules = service.listEnabledByScene("LOGIN");

        assertEquals(2, rules.size());
        assertEquals(1, rules.get(0).getPriority());
        assertEquals(3, rules.get(1).getPriority());
    }

    @Test
    void stats_shouldReturnRuleStats() {
        RiskRuleDomainValueObj active = new RiskRuleDomainValueObj("id-1", "RULE-001", "名1", "LOGIN", 1, "{}",
                "DENY", "消息1", "ACTIVE", LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false);
        RiskRuleDomainValueObj inactive = new RiskRuleDomainValueObj("id-2", "RULE-002", "名2", "LOGIN", 2, "{}",
                "ALLOW", "消息2", "INACTIVE", LocalDateTime.now(), LocalDateTime.now(), "admin", "admin", false);
        PageResult<RiskRuleDomainValueObj> page = new PageResult<>(List.of(active, inactive), 2, 1, 10000);
        when(ruleRepository.page(any(RiskRuleQueryDomainValueObj.class))).thenReturn(page);

        TestIo.output("total", 2);
        TestIo.output("enabled", 1);
        TestIo.output("disabled", 1);
        com.drizzlepal.domains.risk.application.dto.RuleStatsAppDto stats = service.stats();

        assertEquals(2, stats.getTotalRules());
        assertEquals(1, stats.getEnabledRules());
        assertEquals(1, stats.getDisabledRules());
    }

}
