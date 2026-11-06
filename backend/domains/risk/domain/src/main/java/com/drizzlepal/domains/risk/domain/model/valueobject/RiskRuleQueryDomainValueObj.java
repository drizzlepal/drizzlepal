package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 风控规则分页查询条件：全字段可空，为空即不过滤。
 */
@AllArgsConstructor
@Data
public class RiskRuleQueryDomainValueObj implements DomainValueObject {

    /** 分页页码，从 1 开始 */
    int page;

    /** 每页显示条数 */
    int size;

    /** 规则编码 */
    String code;

    /** 规则名称 */
    String name;

    /** 适用业务场景 */
    String scene;

    /** 规则状态 */
    String status;

    /** 关键字搜索词，用于模糊匹配 */
    String keyword;

}
