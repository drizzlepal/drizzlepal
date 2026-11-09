package com.drizzlepal.domains.risk.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistQueryDomainValueObj;

/**
 * 白名单仓储。
 */
public interface RiskWhitelistRepositoryDomainRepository extends DomainRepository {

    /** 保存白名单。 */
    void save(RiskWhitelistDomainValueObj whitelist);

    /** 按 ID 查找白名单。 */
    Optional<RiskWhitelistDomainValueObj> findById(String id);

    /** 判断白名单条目是否存在。 */
    boolean exists(String type, String value);

    /** 分页查询白名单。 */
    PageResult<RiskWhitelistDomainValueObj> page(RiskWhitelistQueryDomainValueObj query);

    /** 按 ID 删除白名单。 */
    void delete(String id);
}
