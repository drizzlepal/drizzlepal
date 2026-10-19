package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

public class OrganizationId extends AbstractDomainValueObject {

    private final String value;

    /**
     * 构造组织ID值对象。
     *
     * @param value
     *        组织ID
     */
    public OrganizationId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("OrganizationId must not be blank");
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
        OrganizationId that = (OrganizationId) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
