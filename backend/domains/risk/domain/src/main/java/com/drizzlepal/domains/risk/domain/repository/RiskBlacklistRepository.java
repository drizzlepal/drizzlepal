package com.drizzlepal.domains.risk.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklist;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistId;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistQuery;

/**
 * 黑名单仓储。
 */
public interface RiskBlacklistRepository extends DomainRepository {

    void save(RiskBlacklist blacklist);

    Optional<RiskBlacklist> findById(String id);

    boolean exists(String type, String value);

    PageResult<RiskBlacklist> page(RiskBlacklistQuery query);

    void delete(String id);
}
