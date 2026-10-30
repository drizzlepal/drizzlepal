package com.drizzlepal.domains.risk.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistIdDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistQueryDomainValueObj;

/**
 * 黑名单仓储。
 */
public interface RiskBlacklistRepositoryDomainRepository extends DomainRepository {

    void save(RiskBlacklistDomainValueObj blacklist);

    Optional<RiskBlacklistDomainValueObj> findById(String id);

    boolean exists(String type, String value);

    PageResult<RiskBlacklistDomainValueObj> page(RiskBlacklistQueryDomainValueObj query);

    void delete(String id);
}
