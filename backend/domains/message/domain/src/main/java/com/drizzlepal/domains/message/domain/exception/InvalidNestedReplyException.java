package com.drizzlepal.domains.message.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 嵌套回复非法异常：回复目标已是一级回复时抛出。 */
public class InvalidNestedReplyException extends DomainException {

    public InvalidNestedReplyException(String message) {
        super(message);
    }

}
