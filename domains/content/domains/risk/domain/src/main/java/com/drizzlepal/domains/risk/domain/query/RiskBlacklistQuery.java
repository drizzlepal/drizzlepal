package com.drizzlepal.domains.risk.domain.query;

/**
 * 黑名单分页查询条件：全字段可空，为空即不过滤。
 */
public record RiskBlacklistQuery(int page, int size, String type, String value, String keyword) {
}
