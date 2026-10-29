package com.drizzlepal.domains.risk.domain.model.valueobject;

/**
 * 白名单分页查询条件：全字段可空，为空即不过滤。
 */
public record RiskWhitelistQuery(int page, int size, String type, String value, String keyword) {}
