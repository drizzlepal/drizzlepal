package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

/** 风险事件 ID 值对象。 */
public class RiskEventIdDomainValueObj extends AbstractDomainValueObject {

    /** 风险事件 ID 值。 */
    private final String value;

    /** 构造风控事件 ID。 */
    public RiskEventIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("风险事件 ID 不能为空");
        }
        this.value = value;
    }

    /** 获取风险事件 ID 值。 */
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
        RiskEventIdDomainValueObj that = (RiskEventIdDomainValueObj) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
