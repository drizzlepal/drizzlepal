package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 风险评分档案：用户/设备的历史风险评分趋势，用于辅助判定。
 */
public record RiskScoreProfileDomainValueObj(String id, String targetType, String targetId, int score, String level,
        LocalDateTime updatedAt, String updatedBy) implements DomainValueObject {
}
