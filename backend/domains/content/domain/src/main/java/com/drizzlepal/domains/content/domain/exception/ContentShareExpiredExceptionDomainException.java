package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容分享链接已过期异常。 */
public class ContentShareExpiredExceptionDomainException extends DomainException {

    public ContentShareExpiredExceptionDomainException(String token) {
        super("分享链接已过期: " + token);
    }

}
