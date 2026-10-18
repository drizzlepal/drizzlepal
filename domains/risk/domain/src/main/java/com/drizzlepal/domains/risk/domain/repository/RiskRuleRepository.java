package com.drizzlepal.domains.risk.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.risk.domain.model.RiskRule;
import com.drizzlepal.domains.risk.domain.query.RiskRuleQuery;
import com.drizzlepal.domains.common.domain.structure.PageResult;

/**
 * 风控规则仓储。
 */
public interface RiskRuleRepository {

    void save(RiskRule rule);

    Optional<RiskRule> findById(String id);

    Optional<RiskRule> findByCode(String code);

    PageResult<RiskRule> page(RiskRuleQuery query);

    void update(RiskRule rule);

    void delete(String id);

    long countByScene(String scene);
}
