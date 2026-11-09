package com.drizzlepal.domains.resume.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 简历模板标识。 */
public final class ResumeTemplateIdDomainValueObj extends AbstractDomainValueObject {

    /**
     * 简历模板标识值
     */
    private final String value;

    /**
     * 构造简历模板标识。
     *
     * @param value
     *        标识值，不能为空或空白
     */
    public ResumeTemplateIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("简历模板标识不能为空");
        }
        this.value = value;
    }

    /** 获取简历模板标识值。 */
    public String getValue() {
        return value;
    }

}
