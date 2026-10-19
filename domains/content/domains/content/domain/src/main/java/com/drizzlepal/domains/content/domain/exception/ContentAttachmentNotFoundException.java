package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容附件不存在异常。 */
public class ContentAttachmentNotFoundException extends DomainException {

    public ContentAttachmentNotFoundException(String attachmentId) {
        super("内容附件不存在: " + attachmentId);
    }

}
