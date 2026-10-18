package com.drizzlepal.domains.risk.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.risk.domain.model.RiskWhitelist;
import com.drizzlepal.domains.risk.domain.query.RiskWhitelistQuery;
import com.drizzlepal.domains.common.domain.structure.PageResult;

/**
 * 白名单仓储。
 */
public interface RiskWhitelistRepository {

    void save(RiskWhitelist whitelist);

    Optional<RiskWhitelist> findById(String id);

    boolean exists(String type, String value);

    PageResult<RiskWhitelist> page(RiskWhitelistQuery query);

    void delete(String id);
}
