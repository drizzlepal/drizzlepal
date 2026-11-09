package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

/** 黑名单 ID 值对象。 */
public class RiskBlacklistIdDomainValueObj extends AbstractDomainValueObject {

    /** 黑名单 ID 值。 */
    private final String value;

    /** 构造黑名单 ID。 */
    public RiskBlacklistIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("黑名单 ID 不能为空");
        }
        this.value = value;
    }

    /** 获取黑名单 ID 值。 */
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
        RiskBlacklistIdDomainValueObj that = (RiskBlacklistIdDomainValueObj) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
