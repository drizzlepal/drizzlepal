package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

/** 风控规则 ID 值对象。 */
public class RiskRuleId extends AbstractDomainValueObject {

    private final String value;

    /** 构造风控规则 ID。 */
    public RiskRuleId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("风控规则 ID 不能为空");
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RiskRuleId that = (RiskRuleId) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
