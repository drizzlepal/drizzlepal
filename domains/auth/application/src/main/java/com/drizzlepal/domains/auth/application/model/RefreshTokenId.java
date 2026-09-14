package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

public class RefreshTokenId extends AbstractDomainValueObject {

    private final String value;

    /**
     * 构造刷新令牌ID。
     *
     * @param value
     *        刷新令牌标识值
     */
    public RefreshTokenId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("刷新令牌ID不能为空");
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
        RefreshTokenId that = (RefreshTokenId) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
