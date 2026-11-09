package com.drizzlepal.domains.tool.domain.model.valueobject;

import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 工具标识。 */
public final class ToolIdDomainValueObj extends AbstractDomainValueObject {

    /** 工具标识值。 */
    private final String value;

    /**
     * 构造工具标识。
     *
     * @param value
     *        标识值
     */
    public ToolIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("工具标识不能为空");
        }
        this.value = value;
    }

    /** 获取工具标识值。 */
    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ToolIdDomainValueObj other)) {
            return false;
        }
        return Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
