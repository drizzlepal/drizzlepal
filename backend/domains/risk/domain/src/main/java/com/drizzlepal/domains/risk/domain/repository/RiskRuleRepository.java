package com.drizzlepal.domains.risk.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRule;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleId;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQuery;

/**
 * 风控规则仓储。
 */
public interface RiskRuleRepository extends DomainRepository {

    void save(RiskRule rule);

    Optional<RiskRule> findById(String id);

    Optional<RiskRule> findByCode(String code);

    PageResult<RiskRule> page(RiskRuleQuery query);

    void update(RiskRule rule);

    void delete(String id);

    long countByScene(String scene);
}
