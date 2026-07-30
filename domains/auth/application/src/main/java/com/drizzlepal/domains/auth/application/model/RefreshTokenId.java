package com.drizzlepal.domains.auth.application.model;

import java.util.Objects;

public class RefreshTokenId {

    private final String value;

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
