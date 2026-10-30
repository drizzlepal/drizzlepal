package com.drizzlepal.domains.risk.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistIdDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistQueryDomainValueObj;

/**
 * 白名单仓储。
 */
public interface RiskWhitelistRepositoryDomainRepository extends DomainRepository {

    void save(RiskWhitelistDomainValueObj whitelist);

    Optional<RiskWhitelistDomainValueObj> findById(String id);

    boolean exists(String type, String value);

    PageResult<RiskWhitelistDomainValueObj> page(RiskWhitelistQueryDomainValueObj query);

    void delete(String id);
}
