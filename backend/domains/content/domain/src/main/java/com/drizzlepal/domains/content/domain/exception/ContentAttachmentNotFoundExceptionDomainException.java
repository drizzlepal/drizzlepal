package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容附件不存在异常。 */
public class ContentAttachmentNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造内容附件不存在异常。
     *
     * @param attachmentId 附件 ID
     */
    public ContentAttachmentNotFoundExceptionDomainException(String attachmentId) {
        super("内容附件不存在: " + attachmentId);
    }

}
