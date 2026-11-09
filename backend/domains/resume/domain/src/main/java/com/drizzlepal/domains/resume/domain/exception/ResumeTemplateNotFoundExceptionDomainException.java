package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 简历模板不存在异常。 */
public class ResumeTemplateNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造简历模板不存在异常。
     *
     * @param templateId 模板 ID
     */
    public ResumeTemplateNotFoundExceptionDomainException(String templateId) {
        super("简历模板不存在: " + templateId);
    }

}
