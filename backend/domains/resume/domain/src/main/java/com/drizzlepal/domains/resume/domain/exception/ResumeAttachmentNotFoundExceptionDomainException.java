package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 简历附件不存在异常。 */
public class ResumeAttachmentNotFoundExceptionDomainException extends DomainException {

    /** 构造简历附件不存在异常。 */
    public ResumeAttachmentNotFoundExceptionDomainException(String attachmentId) {
        super("简历附件不存在: " + attachmentId);
    }

}