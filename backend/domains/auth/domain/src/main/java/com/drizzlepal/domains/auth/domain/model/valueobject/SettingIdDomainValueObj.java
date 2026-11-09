package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.util.Objects;

/** 设置项 ID 值对象。 */
public final class SettingIdDomainValueObj implements DomainValueObject {

    /** 设置项 ID 值。 */
    private final String value;

    /**
     * 构造设置项ID值对象。
     *
     * @param value
     *        设置项ID
     */
    public SettingIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("设置项 ID 不能为空");
        }
        this.value = value.trim();
    }

    /** 获取设置项 ID 值。 */
    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SettingIdDomainValueObj that)) {
            return false;
        }
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }

}
