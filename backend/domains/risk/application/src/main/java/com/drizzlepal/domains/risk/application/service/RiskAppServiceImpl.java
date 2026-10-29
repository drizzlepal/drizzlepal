package com.drizzlepal.domains.risk.application.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.risk.application.exception.RiskRuleDuplicateAppException;
import com.drizzlepal.domains.risk.application.exception.RiskRuleNotFoundAppException;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRule;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQuery;
import com.drizzlepal.domains.risk.application.dto.RuleStatsAppDto;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风控规则管理服务实现。
 */
public class RiskAppServiceImpl implements RiskAppService, ApplicationService {

    private final RiskRuleRepository ruleRepository;

    public RiskAppServiceImpl(RiskRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    @Override
    public RiskRule create(String code, String name, String scene, int priority, String conditionsJson, String action,
            String message, String operatorId) {
        if (ruleRepository.findByCode(code).isPresent()) {
            throw new RiskRuleDuplicateAppException("规则编码已存在: " + code);
        }
        String id = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        RiskRule rule = new RiskRule(id, code, name, scene, priority, conditionsJson, action, message, "ACTIVE", now,
                now, operatorId, operatorId, false);
        ruleRepository.save(rule);
        return rule;
    }

    @Override
    public RiskRule update(String id, String name, String scene, int priority, String conditionsJson, String action,
            String message, String operatorId) {
        RiskRule rule = ruleRepository.findById(id).orElseThrow(() -> new RiskRuleNotFoundAppException("规则不存在: " + id));
        LocalDateTime now = LocalDateTime.now();
        RiskRule updated = new RiskRule(rule.id(), rule.code(), name, scene, priority, conditionsJson, action, message,
                rule.status(), rule.createdAt(), now, rule.createdBy(), operatorId, rule.deleted());
        ruleRepository.update(updated);
        return updated;
    }

    @Override
    public void enable(String id, String operatorId) {
        RiskRule rule = ruleRepository.findById(id).orElseThrow(() -> new RiskRuleNotFoundAppException("规则不存在: " + id));
        LocalDateTime now = LocalDateTime.now();
        RiskRule updated = new RiskRule(rule.id(), rule.code(), rule.name(), rule.scene(), rule.priority(),
                rule.conditionsJson(), rule.action(), rule.message(), "ACTIVE", rule.createdAt(), now, rule.createdBy(),
                operatorId, rule.deleted());
        ruleRepository.update(updated);
    }

    @Override
    public void disable(String id, String operatorId) {
        RiskRule rule = ruleRepository.findById(id).orElseThrow(() -> new RiskRuleNotFoundAppException("规则不存在: " + id));
        LocalDateTime now = LocalDateTime.now();
        RiskRule updated = new RiskRule(rule.id(), rule.code(), rule.name(), rule.scene(), rule.priority(),
                rule.conditionsJson(), rule.action(), rule.message(), "INACTIVE", rule.createdAt(), now,
                rule.createdBy(), operatorId, rule.deleted());
        ruleRepository.update(updated);
    }

    @Override
    public void delete(String id) {
        if (!ruleRepository.findById(id).isPresent()) {
            throw new RiskRuleNotFoundAppException("规则不存在: " + id);
        }
        ruleRepository.delete(id);
    }

    @Override
    public PageResult<RiskRule> page(String code, String name, String scene, String status, int page, int size) {
        RiskRuleQuery query = new RiskRuleQuery(page, size, code, name, scene, status, null);
        return ruleRepository.page(query);
    }

    @Override
    public RiskRule detail(String id) {
        return ruleRepository.findById(id).orElseThrow(() -> new RiskRuleNotFoundAppException("规则不存在: " + id));
    }

    @Override
    public List<RiskRule> listEnabledByScene(String scene) {
        return ruleRepository.page(new RiskRuleQuery(1, 1000, null, null, scene, "ACTIVE", null)).getRecords().stream()
                .sorted(Comparator.comparingInt(RiskRule::priority)).collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public RuleStatsAppDto stats() {
        int total = 0;
        int enabled = 0;
        int disabled = 0;
        RiskRuleQuery query = new RiskRuleQuery(1, 10000, null, null, null, null, null);
        PageResult<RiskRule> page = ruleRepository.page(query);
        List<RiskRule> records = page.getRecords();
        total = records.size();
        for (RiskRule rule : records) {
            if ("ACTIVE".equals(rule.status())) {
                enabled++;
            } else {
                disabled++;
            }
        }
        return new RuleStatsAppDto(total, enabled, disabled);
    }
}
