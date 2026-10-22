package com.drizzlepal.domains.message.domain.exception;

import com.drizzlepal.domains.common.domain.exception.NotFoundException;

/** 消息不存在异常，映射为 HTTP 404。 */
public class MessageNotFoundException extends NotFoundException {

    public MessageNotFoundException(String messageId) {
        super("消息不存在: " + messageId);
    }

}
