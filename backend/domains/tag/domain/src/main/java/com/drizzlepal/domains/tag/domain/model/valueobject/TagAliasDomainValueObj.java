package com.drizzlepal.domains.tag.domain.model.valueobject;

import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/**
 * 标签别名值对象：别名全局唯一，可解析到任一标签，用于外部系统用别名引用标签。
 */
public class TagAliasDomainValueObj extends AbstractDomainValueObject {

    /** 标签别名文本。 */
    private final String value;

    /**
     * 构造标签别名。
     *
     * @param value
     *        别名文本
     */
    public TagAliasDomainValueObj(String value) {
        this.value = value == null ? null : value.trim();
    }

    /**
     * 别名是否可用（非空白）。
     *
     * @return 可用返回 {@code true}
     */
    public boolean isPresent() {
        return value != null && !value.isBlank();
    }

    /** 获取标签别名文本。 */
    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TagAliasDomainValueObj)) {
            return false;
        }
        return Objects.equals(value, ((TagAliasDomainValueObj) other).value);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }

    @Override
    public String toString() {
        return value;
    }

}
