package com.drizzlepal.domains.risk.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj;

/**
 * 风控规则仓储。
 */
public interface RiskRuleRepositoryDomainRepository extends DomainRepository {

    /** 保存风控规则。 */
    void save(RiskRuleDomainValueObj rule);

    /** 按 ID 查找风控规则。 */
    Optional<RiskRuleDomainValueObj> findById(String id);

    /** 按编码查找风控规则。 */
    Optional<RiskRuleDomainValueObj> findByCode(String code);

    /** 分页查询风控规则。 */
    PageResult<RiskRuleDomainValueObj> page(RiskRuleQueryDomainValueObj query);

    /** 更新风控规则。 */
    void update(RiskRuleDomainValueObj rule);

    /** 按 ID 删除风控规则。 */
    void delete(String id);

    /** 按场景统计规则数量。 */
    long countByScene(String scene);
}
