package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 风险事件分页查询条件：全字段可空，为空即不过滤。
 */
@AllArgsConstructor
@Data
public class RiskEventQueryDomainValueObj implements DomainValueObject {

    /** 分页页码，从 1 开始 */
    int page;

    /** 每页显示条数 */
    int size;

    /** 开始时间（查询范围下限） */
    LocalDateTime timeFrom;

    /** 结束时间（查询范围上限） */
    LocalDateTime timeTo;

    /** 业务场景 */
    String scene;

    /** 风险等级 */
    String riskLevel;

    /** 判定决策 */
    String decision;

    /** 用户 ID */
    String userId;

    /** 设备指纹等标识符 */
    String identifier;

    /** 链路追踪 ID */
    String traceId;

    /** 关键字搜索词，用于模糊匹配 */
    String keyword;

}
