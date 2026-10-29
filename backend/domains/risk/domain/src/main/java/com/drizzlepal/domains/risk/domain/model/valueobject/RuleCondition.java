package com.drizzlepal.domains.risk.domain.model.valueobject;

/**
 * 规则条件：单个条件，字段名 + 操作符 + 字段值。
 */
public record RuleCondition(String field, String op, String value) {}
