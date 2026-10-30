package com.drizzlepal.domains.risk.application.service;

import java.util.List;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.application.dto.RuleStatsAppDto;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风控规则管理服务。
 */
public interface RiskAppService extends ApplicationService {

    RiskRuleDomainValueObj create(String code, String name, String scene, int priority, String conditionsJson, String action,
            String message, String operatorId);

    RiskRuleDomainValueObj update(String id, String name, String scene, int priority, String conditionsJson, String action,
            String message, String operatorId);

    void enable(String id, String operatorId);

    void disable(String id, String operatorId);

    void delete(String id);

    PageResult<RiskRuleDomainValueObj> page(String code, String name, String scene, String status, int page, int size);

    RiskRuleDomainValueObj detail(String id);

    List<RiskRuleDomainValueObj> listEnabledByScene(String scene);

    RuleStatsAppDto stats();
}
