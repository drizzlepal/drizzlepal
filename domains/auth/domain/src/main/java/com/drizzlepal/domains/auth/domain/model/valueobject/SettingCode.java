package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.util.Objects;

/** 设置项编码值对象。 */
public final class SettingCode {

    private final String value;

    /**
     * 构造设置项编码值对象。
     *
     * @param value
     *        设置项编码
     */
    public SettingCode(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("设置项编码不能为空");
        }
        this.value = value.trim();
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SettingCode that)) {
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
