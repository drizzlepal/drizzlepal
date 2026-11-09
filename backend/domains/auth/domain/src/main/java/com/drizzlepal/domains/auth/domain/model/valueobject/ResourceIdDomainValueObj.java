package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

public class ResourceIdDomainValueObj extends AbstractDomainValueObject {

    /** 资源 ID 值。 */
    private final String value;

    /**
     * 构造资源ID值对象。
     *
     * @param value
     *        资源ID
     */
    public ResourceIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("资源ID不能为空");
        }
        this.value = value;
    }

    /** 获取资源 ID 值。 */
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
        ResourceIdDomainValueObj that = (ResourceIdDomainValueObj) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
