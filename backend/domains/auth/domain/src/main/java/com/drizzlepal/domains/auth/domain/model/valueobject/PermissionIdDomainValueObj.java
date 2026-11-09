package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

public class PermissionIdDomainValueObj extends AbstractDomainValueObject {

    /** 权限 ID 值。 */
    private final String value;

    /**
     * 构造权限ID值对象。
     *
     * @param value
     *        权限ID
     */
    public PermissionIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("权限ID不能为空");
        }
        this.value = value;
    }

    /** 获取权限 ID 值。 */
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
        PermissionIdDomainValueObj that = (PermissionIdDomainValueObj) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
