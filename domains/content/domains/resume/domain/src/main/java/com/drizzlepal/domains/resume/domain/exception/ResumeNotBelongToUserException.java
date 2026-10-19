package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 简历不属于当前用户异常。 */
public class ResumeNotBelongToUserException extends DomainException {

    public ResumeNotBelongToUserException(String resumeId) {
        super("简历不属于当前用户: " + resumeId);
    }

}
