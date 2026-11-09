package com.drizzlepal.domains.port.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/** 端口标识。 */
public class PortIdDomainValueObj implements DomainValueObject {

    /**
     * 标识值
     */
    private final String value;

    /**
     * 构造端口标识。
     *
     * @param value
     *        标识值，不能为空或空白
     */
    public PortIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("端口标识不能为空");
        }
        this.value = value;
    }

    /**
     * 静态工厂方法。
     */
    public static PortIdDomainValueObj of(String value) {
        return new PortIdDomainValueObj(value);
    }

    /** 获取端口 ID 值。 */
    public String getValue() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }
}
