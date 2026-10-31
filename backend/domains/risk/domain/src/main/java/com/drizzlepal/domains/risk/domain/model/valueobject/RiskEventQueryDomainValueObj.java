package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 风险事件分页查询条件：全字段可空，为空即不过滤。
 */
public record RiskEventQueryDomainValueObj(int page, int size, LocalDateTime timeFrom, LocalDateTime timeTo,
        String scene, String riskLevel, String decision, String userId, String identifier, String traceId,
        String keyword) implements DomainValueObject {}
