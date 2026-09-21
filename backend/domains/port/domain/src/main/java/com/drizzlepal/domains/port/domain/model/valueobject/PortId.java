package com.drizzlepal.domains.port.domain.model.valueobject;

/** 端口标识。 */
public class PortId {

    private final String value;

    /**
     * 构造端口标识。
     *
     * @param value
     *        标识值，不能为空或空白
     */
    public PortId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("端口标识不能为空");
        }
        this.value = value;
    }

    /**
     * 静态工厂方法。
     */
    public static PortId of(String value) {
        return new PortId(value);
    }

    public String getValue() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }
}