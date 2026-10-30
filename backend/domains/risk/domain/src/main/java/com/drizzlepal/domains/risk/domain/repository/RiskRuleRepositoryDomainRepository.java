package com.drizzlepal.domains.risk.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleIdDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj;

/**
 * 风控规则仓储。
 */
public interface RiskRuleRepositoryDomainRepository extends DomainRepository {

    void save(RiskRuleDomainValueObj rule);

    Optional<RiskRuleDomainValueObj> findById(String id);

    Optional<RiskRuleDomainValueObj> findByCode(String code);

    PageResult<RiskRuleDomainValueObj> page(RiskRuleQueryDomainValueObj query);

    void update(RiskRuleDomainValueObj rule);

    void delete(String id);

    long countByScene(String scene);
}
