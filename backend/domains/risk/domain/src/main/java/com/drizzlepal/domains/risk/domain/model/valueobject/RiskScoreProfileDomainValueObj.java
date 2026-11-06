package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 风险评分档案：用户/设备的历史风险评分趋势，用于辅助判定。
 */
@AllArgsConstructor
@Data
public class RiskScoreProfileDomainValueObj implements DomainValueObject {

    /** 档案 ID（主键） */
    String id;

    /** 目标类型（如 用户、设备） */
    String targetType;

    /** 目标 ID */
    String targetId;

    /** 风险评分 */
    int score;

    /** 风险等级 */
    String level;

    /** 更新时间 */
    LocalDateTime updatedAt;

    /** 更新人 */
    String updatedBy;

}
