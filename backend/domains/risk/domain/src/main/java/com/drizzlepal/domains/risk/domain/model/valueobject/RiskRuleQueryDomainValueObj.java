package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 风控规则分页查询条件：全字段可空，为空即不过滤。
 */
public record RiskRuleQueryDomainValueObj(int page, int size, String code, String name, String scene, String status,
        String keyword) implements DomainValueObject {
}
