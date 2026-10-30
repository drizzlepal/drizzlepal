package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 简历不存在异常。 */
public class ResumeNotFoundExceptionDomainException extends DomainException {

    public ResumeNotFoundExceptionDomainException(String resumeId) {
        super("简历不存在: " + resumeId);
    }

}
