package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容不存在异常。 */
public class ContentNotFoundException extends DomainException {

    public ContentNotFoundException(String contentId) {
        super("内容不存在: " + contentId);
    }

}
