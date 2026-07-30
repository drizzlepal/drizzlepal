package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.util.Objects;

public class PermissionId {

    private final String value;

    public PermissionId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("权限ID不能为空");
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
        PermissionId that = (PermissionId) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
