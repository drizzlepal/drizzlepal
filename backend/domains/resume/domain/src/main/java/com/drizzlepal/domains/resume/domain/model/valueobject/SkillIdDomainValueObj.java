package com.drizzlepal.domains.resume.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 技能标识。 */
public final class SkillIdDomainValueObj extends AbstractDomainValueObject {

    /**
     * 技能标识值
     */
    private final String value;

    /**
     * 构造技能标识。
     *
     * @param value
     *        标识值，不能为空或空白
     */
    public SkillIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("技能标识不能为空");
        }
        this.value = value;
    }

    /** 获取技能标识值。 */
    public String getValue() {
        return value;
    }

}
