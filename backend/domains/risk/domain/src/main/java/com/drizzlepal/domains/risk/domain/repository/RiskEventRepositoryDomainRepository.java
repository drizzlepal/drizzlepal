package com.drizzlepal.domains.risk.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQueryDomainValueObj;

/**
 * 风险事件仓储。
 */
public interface RiskEventRepositoryDomainRepository extends DomainRepository {

    /** 保存风险事件。 */
    void save(RiskEventDomainValueObj event);

    /** 按 ID 查找风险事件。 */
    Optional<RiskEventDomainValueObj> findById(String id);

    /** 分页查询风险事件。 */
    PageResult<RiskEventDomainValueObj> page(RiskEventQueryDomainValueObj query);

    /** 按链路 ID 查找风险事件列表。 */
    List<RiskEventDomainValueObj> findByTraceId(String traceId);

    /** 按级别统计指定时间后的事件数量。 */
    Map<String, Long> countByLevelSince(LocalDateTime since);

    /** 按决策统计指定时间后的事件数量。 */
    Map<String, Long> countByDecisionSince(LocalDateTime since);

    /** 删除指定时间前的事件，返回删除数量。 */
    long deleteOccurredBefore(LocalDateTime threshold);
}
