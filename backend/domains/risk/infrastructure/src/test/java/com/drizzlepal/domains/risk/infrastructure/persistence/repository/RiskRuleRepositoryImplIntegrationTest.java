package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;
import com.drizzlepal.domains.risk.infrastructure.AbstractRiskIntegrationTest;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 风控规则仓储集成测试：创建/分页/启停/删除/按场景计数往返。
 */
class RiskRuleRepositoryImplIntegrationTest extends AbstractRiskIntegrationTest {

    private static final LocalDateTime NOW = LocalDateTime.now();

    @Autowired
    private RiskRuleRepositoryDomainRepository ruleRepository;

    @BeforeEach
    void cleanUp() {
        // 通过仓储分页查询后逐条删除，避免直接操作 mapper
        PageResult<RiskRuleDomainValueObj> page = ruleRepository
                .page(new RiskRuleQueryDomainValueObj(1, 1000, null, null, null, null, null));
        for (RiskRuleDomainValueObj rule : page.getRecords()) {
            ruleRepository.delete(rule.getId());
        }
    }

    @Test
    void saveAndFindById_shouldRoundTrip() {
        TestIo.input("rule.code", "RULE-LOGIN-001");
        RiskRuleDomainValueObj rule = new RiskRuleDomainValueObj("r1", "RULE-LOGIN-001", "登录频度限制", "LOGIN", 10,
                "[{\"field\":\"ip\",\"op\":\"in\",\"value\":\"1.2.3.4\"}]", "CHALLENGE", "命中登录限流规则", "ACTIVE", NOW, NOW,
                "admin", null, false);
        ruleRepository.save(rule);

        RiskRuleDomainValueObj found = ruleRepository.findById("r1").orElseThrow();

        TestIo.output("found.code", found.getCode());
        TestIo.output("found.scene", found.getScene());
        assertEquals("RULE-LOGIN-001", found.getCode());
        assertEquals("LOGIN", found.getScene());
        assertEquals("CHALLENGE", found.getAction());
        assertTrue(found.getId() != null && !found.getId().isBlank());
    }

    @Test
    void findByCode_shouldMatchExactCode() {
        TestIo.input("rule.code", "RULE-TRANSFER-001");
        ruleRepository.save(new RiskRuleDomainValueObj("r2", "RULE-TRANSFER-001", "转账风控规则", "TRANSFER", 5, null, "DENY",
                "拒绝高风险转账", "ACTIVE", NOW, NOW, "admin", null, false));

        RiskRuleDomainValueObj found = ruleRepository.findByCode("RULE-TRANSFER-001").orElseThrow();

        TestIo.output("found.name", found.getName());
        assertEquals("RULE-TRANSFER-001", found.getCode());
        assertEquals("TRANSFER", found.getScene());
    }

    @Test
    void page_shouldFilterBySceneAndStatus() {
        TestIo.input("page.scene", "LOGIN");
        ruleRepository.save(new RiskRuleDomainValueObj("r3", "RULE-LOGIN-002", "登录规则 A", "LOGIN", 1, null, "ALLOW",
                null, "ACTIVE", NOW, NOW, "admin", null, false));
        ruleRepository.save(new RiskRuleDomainValueObj("r4", "RULE-LOGIN-003", "登录规则 B", "LOGIN", 2, null, "CHALLENGE",
                null, "ACTIVE", NOW, NOW, "admin", null, false));
        ruleRepository.save(new RiskRuleDomainValueObj("r5", "RULE-TRANSFER-002", "转账规则", "TRANSFER", 1, null, "DENY",
                null, "ACTIVE", NOW, NOW, "admin", null, false));

        PageResult<RiskRuleDomainValueObj> loginPage = ruleRepository
                .page(new RiskRuleQueryDomainValueObj(1, 20, null, null, "LOGIN", "ACTIVE", null));
        PageResult<RiskRuleDomainValueObj> transferPage = ruleRepository
                .page(new RiskRuleQueryDomainValueObj(1, 20, null, null, "TRANSFER", "ACTIVE", null));

        TestIo.output("loginPage.total", loginPage.getTotal());
        TestIo.output("transferPage.total", transferPage.getTotal());
        assertEquals(2, loginPage.getTotal());
        assertEquals(1, transferPage.getTotal());
        assertEquals(1, loginPage.getRecords().get(0).getPriority()); // priority 升序（数字越小优先级越高）
        assertEquals(2, loginPage.getRecords().get(1).getPriority());
    }

    @Test
    void update_shouldChangeStatus() {
        TestIo.input("update.status", "DISABLED");
        ruleRepository.save(new RiskRuleDomainValueObj("r6", "RULE-LOGIN-004", "待禁用规则", "LOGIN", 1, null, "ALLOW", null,
                "ACTIVE", NOW, NOW, "admin", null, false));

        RiskRuleDomainValueObj rule = ruleRepository.findById("r6").orElseThrow();
        RiskRuleDomainValueObj updated = new RiskRuleDomainValueObj(rule.getId(), rule.getCode(), rule.getName(),
                rule.getScene(), rule.getPriority(), rule.getConditionsJson(), rule.getAction(), rule.getMessage(),
                "DISABLED", rule.getCreatedAt(), NOW, rule.getCreatedBy(), "admin", rule.isDeleted());
        ruleRepository.update(updated);

        RiskRuleDomainValueObj found = ruleRepository.findById("r6").orElseThrow();

        TestIo.output("found.status", found.getStatus());
        assertEquals("DISABLED", found.getStatus());
    }

    @Test
    void delete_shouldRemoveRule() {
        TestIo.input("delete.count", 1);
        ruleRepository.save(new RiskRuleDomainValueObj("r7", "RULE-LOGIN-005", "待删除规则", "LOGIN", 1, null, "ALLOW", null,
                "ACTIVE", NOW, NOW, "admin", null, false));

        ruleRepository.delete("r7");

        assertTrue(ruleRepository.findById("r7").isEmpty());
    }

    @Test
    void countByScene_shouldCountActiveRules() {
        TestIo.input("count.scene", "WITHDRAW");
        ruleRepository.save(new RiskRuleDomainValueObj("r8", "RULE-WITHDRAW-001", "提现规则 A", "WITHDRAW", 1, null, "DENY",
                null, "ACTIVE", NOW, NOW, "admin", null, false));
        ruleRepository.save(new RiskRuleDomainValueObj("r9", "RULE-WITHDRAW-002", "提现规则 B", "WITHDRAW", 2, null,
                "CHALLENGE", null, "ACTIVE", NOW, NOW, "admin", null, false));
        ruleRepository.save(new RiskRuleDomainValueObj("r10", "RULE-WITHDRAW-003", "提现规则 C（已禁用）", "WITHDRAW", 3, null,
                "ALLOW", null, "DISABLED", NOW, NOW, "admin", null, false));

        long count = ruleRepository.countByScene("WITHDRAW");

        TestIo.output("count", count);
        assertEquals(3, count);
    }

}
