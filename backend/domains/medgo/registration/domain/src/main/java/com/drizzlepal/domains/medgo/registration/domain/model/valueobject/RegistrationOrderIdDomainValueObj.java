package com.drizzlepal.domains.medgo.registration.domain.model.valueobject;

import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 挂号单标识。 */
public final class RegistrationOrderIdDomainValueObj extends AbstractDomainValueObject {

    /** 标识值。 */
    private final String value;

    /**
     * 构造挂号单标识。
     *
     * @param value
     *        标识值
     */
    public RegistrationOrderIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("挂号单标识不能为空");
        }
        this.value = value;
    }

    /** 获取标识值。 */
    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof RegistrationOrderIdDomainValueObj other)) {
            return false;
        }
        return Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}