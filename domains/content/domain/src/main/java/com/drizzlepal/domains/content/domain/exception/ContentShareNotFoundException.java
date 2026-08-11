package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容分享链接不存在异常。 */
public class ContentShareNotFoundException extends DomainException {

    public ContentShareNotFoundException(String token) {
        super("分享链接不存在或已失效: " + token);
    }

}
