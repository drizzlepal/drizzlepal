package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容不属于当前用户异常。 */
public class ContentNotBelongToUserExceptionDomainException extends DomainException {

    /**
     * 构造内容不属于当前用户异常。
     *
     * @param contentId 内容 ID
     */
    public ContentNotBelongToUserExceptionDomainException(String contentId) {
        super("内容不属于当前用户: " + contentId);
    }

}
