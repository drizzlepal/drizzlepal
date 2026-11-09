package com.drizzlepal.domains.resume.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 知识条目标识。 */
public final class KnowledgeEntryIdDomainValueObj extends AbstractDomainValueObject {

    /**
     * 知识条目标识值
     */
    private final String value;

    /**
     * 构造知识条目标识。
     *
     * @param value
     *        标识值，不能为空或空白
     */
    public KnowledgeEntryIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("知识条目标识不能为空");
        }
        this.value = value;
    }

    /** 获取知识条目标识值。 */
    public String getValue() {
        return value;
    }

}
