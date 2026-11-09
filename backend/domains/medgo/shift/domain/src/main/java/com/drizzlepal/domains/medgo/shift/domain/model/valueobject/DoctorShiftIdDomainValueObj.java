package com.drizzlepal.domains.medgo.shift.domain.model.valueobject;

import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 号源排班标识。 */
public final class DoctorShiftIdDomainValueObj extends AbstractDomainValueObject {

    /** 标识值。 */
    private final String value;

    /**
     * 构造号源排班标识。
     *
     * @param value
     *        标识值
     */
    public DoctorShiftIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("号源排班标识不能为空");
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
        if (!(obj instanceof DoctorShiftIdDomainValueObj other)) {
            return false;
        }
        return Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}