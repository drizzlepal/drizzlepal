package com.drizzlepal.domains.message.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 消息不存在异常，映射为 HTTP 404。 */
public class MessageNotFoundExceptionDomainException extends DomainException {

    public MessageNotFoundExceptionDomainException(String messageId) {
        super("消息不存在: " + messageId);
    }

}
