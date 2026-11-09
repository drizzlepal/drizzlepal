package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容分享链接已过期异常。 */
public class ContentShareExpiredExceptionDomainException extends DomainException {

    /**
     * 构造内容分享链接已过期异常。
     *
     * @param token 分享链接令牌
     */
    public ContentShareExpiredExceptionDomainException(String token) {
        super("分享链接已过期: " + token);
    }

}
