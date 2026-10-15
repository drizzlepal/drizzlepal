package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 技能不存在异常。 */
public class SkillNotFoundException extends DomainException {

    public SkillNotFoundException(String skillId) {
        super("技能不存在: " + skillId);
    }

}
