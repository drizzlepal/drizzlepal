package com.drizzlepal.domains.risk.application.service;

import java.util.List;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRule;

/**
 * 风控规则管理服务。
 */
public interface RiskAdminService {

    RiskRule create(String code, String name, String scene, int priority, String conditionsJson, String action,
            String message, String operatorId);

    RiskRule update(String id, String name, String scene, int priority, String conditionsJson, String action,
            String message, String operatorId);

    void enable(String id, String operatorId);

    void disable(String id, String operatorId);

    void delete(String id);

    PageResult<RiskRule> page(String code, String name, String scene, String status, int page, int size);

    RiskRule detail(String id);

    List<RiskRule> listEnabledByScene(String scene);

    RuleStats stats();
}
