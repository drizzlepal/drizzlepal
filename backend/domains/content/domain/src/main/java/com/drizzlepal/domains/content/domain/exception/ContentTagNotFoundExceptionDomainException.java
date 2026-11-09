package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容引用的标签不存在异常。 */
public class ContentTagNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造内容引用的标签不存在异常。
     *
     * @param tagId 标签 ID
     */
    public ContentTagNotFoundExceptionDomainException(String tagId) {
        super("内容引用的标签不存在: " + tagId);
    }

}
