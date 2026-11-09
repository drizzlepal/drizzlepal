package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容标识。 */
public final class ContentIdDomainValueObj extends AbstractDomainValueObject {

    /**
     * 标识值，不能为空或空白
     */
    private final String value;

    /**
     * 构造内容标识。
     *
     * @param value
     *        标识值，不能为空或空白
     */
    public ContentIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("内容标识不能为空");
        }
        this.value = value;
    }

    /** 获取标识值。 */
    public String getValue() {
        return value;
    }

}
