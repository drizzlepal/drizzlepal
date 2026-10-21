package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

/** 黑名单 ID 值对象。 */
public class RiskBlacklistId extends AbstractDomainValueObject {

    private final String value;

    /** 构造黑名单 ID。 */
    public RiskBlacklistId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("黑名单 ID 不能为空");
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
        RiskBlacklistId that = (RiskBlacklistId) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
