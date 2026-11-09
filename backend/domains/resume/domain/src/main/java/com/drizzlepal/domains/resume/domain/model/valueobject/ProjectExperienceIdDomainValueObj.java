package com.drizzlepal.domains.resume.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 项目经历标识。 */
public final class ProjectExperienceIdDomainValueObj extends AbstractDomainValueObject {

    /**
     * 项目经历标识值
     */
    private final String value;

    /**
     * 构造项目经历标识。
     *
     * @param value
     *        标识值，不能为空或空白
     */
    public ProjectExperienceIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("项目经历标识不能为空");
        }
        this.value = value;
    }

    /** 获取项目经历标识值。 */
    public String getValue() {
        return value;
    }

}
