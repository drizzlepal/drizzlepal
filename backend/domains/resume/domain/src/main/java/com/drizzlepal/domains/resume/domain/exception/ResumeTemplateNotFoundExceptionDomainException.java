package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 简历模板不存在异常。 */
public class ResumeTemplateNotFoundExceptionDomainException extends DomainException {

    public ResumeTemplateNotFoundExceptionDomainException(String templateId) {
        super("简历模板不存在: " + templateId);
    }

}
