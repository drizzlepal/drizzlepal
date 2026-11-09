package com.drizzlepal.domains.tag.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;
import java.util.Objects;

/** 标签类别标识。 */
public final class TagCategoryIdDomainValueObj extends AbstractDomainValueObject {

    /** 标签类别标识值。 */
    private final String value;

    /**
     * 构造标签类别标识。
     *
     * @param value
     *        标识值
     */
    public TagCategoryIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("标签类别标识不能为空");
        }
        this.value = value;
    }

    /** 获取标签类别标识值。 */
    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof TagCategoryIdDomainValueObj other)) {
            return false;
        }
        return Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
