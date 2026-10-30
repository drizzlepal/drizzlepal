package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 规则条件：单个条件，字段名 + 操作符 + 字段值。
 */
public record RuleConditionDomainValueObj(String field, String op, String value) implements DomainValueObject {
}
