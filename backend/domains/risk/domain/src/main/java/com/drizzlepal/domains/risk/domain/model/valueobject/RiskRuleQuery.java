package com.drizzlepal.domains.risk.domain.model.valueobject;

/**
 * 风控规则分页查询条件：全字段可空，为空即不过滤。
 */
public record RiskRuleQuery(int page, int size, String code, String name, String scene, String status,
        String keyword) {}
