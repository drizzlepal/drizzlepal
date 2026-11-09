package com.drizzlepal.domains.risk.application.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.risk.application.exception.RiskRuleDuplicateAppException;
import com.drizzlepal.domains.risk.application.exception.RiskRuleNotFoundAppException;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj;
import com.drizzlepal.domains.risk.application.dto.RuleStatsAppDto;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风控规则管理服务实现。
 */
public class RiskAppServiceImpl implements RiskAppService, ApplicationService {

    /**
     * 风险规则仓储
     */
    private final RiskRuleRepositoryDomainRepository ruleRepository;

    /** 构造风控规则管理服务实现。 */
    public RiskAppServiceImpl(RiskRuleRepositoryDomainRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    @Override
    public RiskRuleDomainValueObj create(String code, String name, String scene, int priority, String conditionsJson,
            String action, String message, String operatorId) {
        if (ruleRepository.findByCode(code).isPresent()) {
            throw new RiskRuleDuplicateAppException("规则编码已存在: " + code);
        }
        String id = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        RiskRuleDomainValueObj rule = new RiskRuleDomainValueObj(id, code, name, scene, priority, conditionsJson,
                action, message, "ACTIVE", now, now, operatorId, operatorId, false);
        ruleRepository.save(rule);
        return rule;
    }

    @Override
    public RiskRuleDomainValueObj update(String id, String name, String scene, int priority, String conditionsJson,
            String action, String message, String operatorId) {
        RiskRuleDomainValueObj rule = ruleRepository.findById(id)
                .orElseThrow(() -> new RiskRuleNotFoundAppException("规则不存在: " + id));
        LocalDateTime now = LocalDateTime.now();
        RiskRuleDomainValueObj updated = new RiskRuleDomainValueObj(rule.getId(), rule.getCode(), name, scene, priority,
                conditionsJson, action, message, rule.getStatus(), rule.getCreatedAt(), now, rule.getCreatedBy(), operatorId,
                rule.isDeleted());
        ruleRepository.update(updated);
        return updated;
    }

    @Override
    public void enable(String id, String operatorId) {
        RiskRuleDomainValueObj rule = ruleRepository.findById(id)
                .orElseThrow(() -> new RiskRuleNotFoundAppException("规则不存在: " + id));
        LocalDateTime now = LocalDateTime.now();
        RiskRuleDomainValueObj updated = new RiskRuleDomainValueObj(rule.getId(), rule.getCode(), rule.getName(), rule.getScene(),
                rule.getPriority(), rule.getConditionsJson(), rule.getAction(), rule.getMessage(), "ACTIVE", rule.getCreatedAt(), now,
                rule.getCreatedBy(), operatorId, rule.isDeleted());
        ruleRepository.update(updated);
    }

    @Override
    public void disable(String id, String operatorId) {
        RiskRuleDomainValueObj rule = ruleRepository.findById(id)
                .orElseThrow(() -> new RiskRuleNotFoundAppException("规则不存在: " + id));
        LocalDateTime now = LocalDateTime.now();
        RiskRuleDomainValueObj updated = new RiskRuleDomainValueObj(rule.getId(), rule.getCode(), rule.getName(), rule.getScene(),
                rule.getPriority(), rule.getConditionsJson(), rule.getAction(), rule.getMessage(), "INACTIVE", rule.getCreatedAt(),
                now, rule.getCreatedBy(), operatorId, rule.isDeleted());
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
    public PageResult<RiskRuleDomainValueObj> page(String code, String name, String scene, String status, int page,
            int size) {
        RiskRuleQueryDomainValueObj query = new RiskRuleQueryDomainValueObj(page, size, code, name, scene, status,
                null);
        return ruleRepository.page(query);
    }

    @Override
    public RiskRuleDomainValueObj detail(String id) {
        return ruleRepository.findById(id).orElseThrow(() -> new RiskRuleNotFoundAppException("规则不存在: " + id));
    }

    @Override
    public List<RiskRuleDomainValueObj> listEnabledByScene(String scene) {
        return ruleRepository.page(new RiskRuleQueryDomainValueObj(1, 1000, null, null, scene, "ACTIVE", null))
                .getRecords().stream().sorted(Comparator.comparingInt(RiskRuleDomainValueObj::getPriority))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public RuleStatsAppDto stats() {
        int total = 0;
        int enabled = 0;
        int disabled = 0;
        RiskRuleQueryDomainValueObj query = new RiskRuleQueryDomainValueObj(1, 10000, null, null, null, null, null);
        PageResult<RiskRuleDomainValueObj> page = ruleRepository.page(query);
        List<RiskRuleDomainValueObj> records = page.getRecords();
        total = records.size();
        for (RiskRuleDomainValueObj rule : records) {
            if ("ACTIVE".equals(rule.getStatus())) {
                enabled++;
            } else {
                disabled++;
            }
        }
        return new RuleStatsAppDto(total, enabled, disabled);
    }
}
