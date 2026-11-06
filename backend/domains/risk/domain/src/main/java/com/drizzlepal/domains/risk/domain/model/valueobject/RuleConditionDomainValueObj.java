package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 规则条件：单个条件，字段名 + 操作符 + 字段值。
 */
@AllArgsConstructor
@Data
public class RuleConditionDomainValueObj implements DomainValueObject {

    /** 条件字段名 */
    String field;

    /** 操作符（如 =、like、in 等） */
    String op;

    /** 字段值 */
    String value;

}
