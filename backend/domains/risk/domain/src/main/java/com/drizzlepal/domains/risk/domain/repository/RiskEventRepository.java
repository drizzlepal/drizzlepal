package com.drizzlepal.domains.risk.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.risk.domain.model.RiskEvent;
import com.drizzlepal.domains.risk.domain.query.RiskEventQuery;
import com.drizzlepal.domains.common.domain.structure.PageResult;

/**
 * 风险事件仓储。
 */
public interface RiskEventRepository {

    void save(RiskEvent event);

    Optional<RiskEvent> findById(String id);

    PageResult<RiskEvent> page(RiskEventQuery query);

    List<RiskEvent> findByTraceId(String traceId);

    Map<String, Long> countByLevelSince(LocalDateTime since);

    Map<String, Long> countByDecisionSince(LocalDateTime since);

    long deleteOccurredBefore(LocalDateTime threshold);
}
