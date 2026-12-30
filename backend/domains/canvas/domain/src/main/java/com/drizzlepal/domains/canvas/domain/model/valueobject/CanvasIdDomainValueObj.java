package com.drizzlepal.domains.canvas.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 画布标识。 */
public final class CanvasIdDomainValueObj extends AbstractDomainValueObject {

    /**
     * 画布标识值
     */
    private final String value;

    /**
     * 构造画布标识。
     *
     * @param value 标识值，不能为空或空白
     */
    public CanvasIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("画布标识不能为空");
        }
        this.value = value;
    }

    /** 获取画布标识值。 */
    public String getValue() {
        return value;
    }

}
