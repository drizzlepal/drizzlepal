package com.drizzlepal.domains.risk.application.admin;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.risk.domain.model.RiskRule;
import com.drizzlepal.domains.risk.domain.query.RiskRuleQuery;

/**
 * 风控规则管理服务。
 */
public interface RiskAdminService {

    RiskRule create(String code, String name, String scene, int priority,
            String conditionsJson, String action, String message, String operatorId);

    RiskRule update(String id, String name, String scene, int priority,
            String conditionsJson, String action, String message, String operatorId);

    void enable(String id, String operatorId);

    void disable(String id, String operatorId);

    void delete(String id);

    PageResult<RiskRule> page(String code, String name, String scene, String status,
            int page, int size);

    RiskRule detail(String id);

    List<RiskRule> listEnabledByScene(String scene);

    RuleStats stats();
}
