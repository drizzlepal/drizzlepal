package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 技能不存在异常。 */
public class SkillNotFoundExceptionDomainException extends DomainException {

    public SkillNotFoundExceptionDomainException(String skillId) {
        super("技能不存在: " + skillId);
    }

}
