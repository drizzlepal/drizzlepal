package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 简历模板不存在异常。 */
public class ResumeTemplateNotFoundException extends DomainException {

    public ResumeTemplateNotFoundException(String templateId) {
        super("简历模板不存在: " + templateId);
    }

}
