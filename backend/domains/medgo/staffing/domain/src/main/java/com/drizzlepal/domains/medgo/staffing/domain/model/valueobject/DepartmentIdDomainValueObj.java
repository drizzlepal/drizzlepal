package com.drizzlepal.domains.medgo.staffing.domain.model.valueobject;

import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 科室标识。 */
public final class DepartmentIdDomainValueObj extends AbstractDomainValueObject {

    /** 标识值。 */
    private final String value;

    /**
     * 构造科室标识。
     *
     * @param value
     *        标识值
     */
    public DepartmentIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("科室标识不能为空");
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
        if (!(obj instanceof DepartmentIdDomainValueObj other)) {
            return false;
        }
        return Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}