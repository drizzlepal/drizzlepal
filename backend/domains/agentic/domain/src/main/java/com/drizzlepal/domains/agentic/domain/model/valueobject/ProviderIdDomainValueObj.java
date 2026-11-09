package com.drizzlepal.domains.agentic.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;
import java.util.UUID;

/** 提供商标识值对象。 */
public class ProviderIdDomainValueObj extends AbstractDomainValueObject {

    /** 提供商 ID 值。 */
    private final UUID value;

    /**
     * 构造提供商ID值对象。
     *
     * @param value
     *        提供商ID
     */
    public ProviderIdDomainValueObj(UUID value) {
        if (value == null) {
            throw new IllegalArgumentException("ProviderIdDomainValueObj value 不能为空");
        }
        this.value = value;
    }

    /** 获取提供商 ID 值。 */
    public UUID getValue() {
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
        ProviderIdDomainValueObj providerId = (ProviderIdDomainValueObj) o;
        return Objects.equals(value, providerId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    /** 生成新的提供商ID。 */
    public static ProviderIdDomainValueObj newId() {
        return new ProviderIdDomainValueObj(UUID.randomUUID());
    }

}