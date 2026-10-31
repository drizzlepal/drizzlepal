package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 风险事件：一次风控判定的不可变流水记录，命中规则与决策结果全部落库，供审计与回溯。
 */
public record RiskEventDomainValueObj(String id, String scene, String traceId, String userId, String identifier,
        String ip, String deviceId, int riskScore, String riskLevel, String decision, String hitRuleCodesJson,
        String message, LocalDateTime occurredAt, LocalDateTime createdAt,
        String createdBy) implements DomainValueObject {}
