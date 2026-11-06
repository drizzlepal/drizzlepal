package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 风险事件：一次风控判定的不可变流水记录，命中规则与决策结果全部落库，供审计与回溯。
 */
@AllArgsConstructor
@Data
public class RiskEventDomainValueObj implements DomainValueObject {

    /** 事件 ID（主键） */
    String id;

    /** 业务场景（如 登录、下单） */
    String scene;

    /** 链路追踪 ID */
    String traceId;

    /** 用户 ID */
    String userId;

    /** 设备指纹等标识符 */
    String identifier;

    /** 客户端 IP */
    String ip;

    /** 设备 ID */
    String deviceId;

    /** 风险评分 */
    int riskScore;

    /** 风险等级 */
    String riskLevel;

    /** 判定决策 */
    String decision;

    /** 命中规则码 JSON 串 */
    String hitRuleCodesJson;

    /** 提示信息 */
    String message;

    /** 事件发生时间 */
    LocalDateTime occurredAt;

    /** 创建时间 */
    LocalDateTime createdAt;

    /** 创建人 */
    String createdBy;

}
