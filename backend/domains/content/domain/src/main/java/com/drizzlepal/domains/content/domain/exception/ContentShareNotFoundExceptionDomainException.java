package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容分享链接不存在异常。 */
public class ContentShareNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造内容分享链接不存在异常。
     *
     * @param token 分享链接令牌
     */
    public ContentShareNotFoundExceptionDomainException(String token) {
        super("分享链接不存在或已失效: " + token);
    }

}
