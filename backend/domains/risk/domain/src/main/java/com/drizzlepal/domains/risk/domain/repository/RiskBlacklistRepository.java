package com.drizzlepal.domains.risk.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.risk.domain.model.RiskBlacklist;
import com.drizzlepal.domains.risk.domain.query.RiskBlacklistQuery;
import com.drizzlepal.domains.common.domain.structure.PageResult;

/**
 * 黑名单仓储。
 */
public interface RiskBlacklistRepository {

    void save(RiskBlacklist blacklist);

    Optional<RiskBlacklist> findById(String id);

    boolean exists(String type, String value);

    PageResult<RiskBlacklist> page(RiskBlacklistQuery query);

    void delete(String id);
}
