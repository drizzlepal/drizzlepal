package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内容正文与类型能力不匹配异常（类型不支持正文 / 格式不在允许集 / 必填正文缺失）。 */
public class ContentBodyNotAllowedExceptionDomainException extends DomainException {

    /**
     * 构造内容正文与类型能力不匹配异常。
     *
     * @param message 异常消息
     */
    public ContentBodyNotAllowedExceptionDomainException(String message) {
        super(message);
    }

}
