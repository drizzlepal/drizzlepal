package com.drizzlepal.domains.risk.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistQueryDomainValueObj;

/**
 * 黑名单仓储。
 */
public interface RiskBlacklistRepositoryDomainRepository extends DomainRepository {

    /** 保存黑名单。 */
    void save(RiskBlacklistDomainValueObj blacklist);

    /** 按 ID 查找黑名单。 */
    Optional<RiskBlacklistDomainValueObj> findById(String id);

    /** 判断黑名单条目是否存在。 */
    boolean exists(String type, String value);

    /** 分页查询黑名单。 */
    PageResult<RiskBlacklistDomainValueObj> page(RiskBlacklistQueryDomainValueObj query);

    /** 按 ID 删除黑名单。 */
    void delete(String id);
}
