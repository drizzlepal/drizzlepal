package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

public class UserIdDomainValueObj extends AbstractDomainValueObject {

    /** 用户 ID 值。 */
    private final String value;

    /**
     * 构造用户ID值对象。
     *
     * @param value
     *        用户ID
     */
    public UserIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        this.value = value;
    }

    /** 获取用户 ID 值。 */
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
        UserIdDomainValueObj userId = (UserIdDomainValueObj) o;
        return Objects.equals(value, userId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
