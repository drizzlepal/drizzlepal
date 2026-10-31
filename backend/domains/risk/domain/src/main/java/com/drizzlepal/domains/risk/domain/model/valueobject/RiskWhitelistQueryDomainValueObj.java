package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 白名单分页查询条件：全字段可空，为空即不过滤。
 */
public record RiskWhitelistQueryDomainValueObj(int page, int size, String type, String value,
        String keyword) implements DomainValueObject {}
