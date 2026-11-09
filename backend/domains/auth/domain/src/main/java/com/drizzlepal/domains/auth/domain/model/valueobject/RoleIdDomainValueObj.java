package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

public class RoleIdDomainValueObj extends AbstractDomainValueObject {

    /** 角色 ID 值。 */
    private final String value;

    /**
     * 构造角色ID值对象。
     *
     * @param value
     *        角色ID
     */
    public RoleIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("角色ID不能为空");
        }
        this.value = value;
    }

    /** 获取角色 ID 值。 */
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
        RoleIdDomainValueObj roleId = (RoleIdDomainValueObj) o;
        return Objects.equals(value, roleId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
