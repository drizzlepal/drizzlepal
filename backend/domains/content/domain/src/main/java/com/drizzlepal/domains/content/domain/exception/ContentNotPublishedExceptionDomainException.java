package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容未发布异常（分享仅对已发布且公开的内容生效）。 */
public class ContentNotPublishedExceptionDomainException extends DomainException {

    /**
     * 构造内容未发布异常。
     *
     * @param contentId 内容 ID
     */
    public ContentNotPublishedExceptionDomainException(String contentId) {
        super("内容未发布，无法创建分享链接: " + contentId);
    }

}
