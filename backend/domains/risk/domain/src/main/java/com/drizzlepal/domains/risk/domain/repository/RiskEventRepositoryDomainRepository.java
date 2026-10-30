package com.drizzlepal.domains.risk.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventIdDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQueryDomainValueObj;

/**
 * 风险事件仓储。
 */
public interface RiskEventRepositoryDomainRepository extends DomainRepository {

    void save(RiskEventDomainValueObj event);

    Optional<RiskEventDomainValueObj> findById(String id);

    PageResult<RiskEventDomainValueObj> page(RiskEventQueryDomainValueObj query);

    List<RiskEventDomainValueObj> findByTraceId(String traceId);

    Map<String, Long> countByLevelSince(LocalDateTime since);

    Map<String, Long> countByDecisionSince(LocalDateTime since);

    long deleteOccurredBefore(LocalDateTime threshold);
}
