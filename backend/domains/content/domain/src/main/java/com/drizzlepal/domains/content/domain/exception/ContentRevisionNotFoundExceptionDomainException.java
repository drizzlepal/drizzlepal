package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容修订版本不存在异常。 */
public class ContentRevisionNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造内容修订版本不存在异常。
     *
     * @param contentId 内容 ID
     * @param revNo     修订版本号
     */
    public ContentRevisionNotFoundExceptionDomainException(String contentId, int revNo) {
        super("内容修订版本不存在: " + contentId + " 版本 " + revNo);
    }

}
