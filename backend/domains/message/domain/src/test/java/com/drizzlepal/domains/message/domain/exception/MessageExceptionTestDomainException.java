package com.drizzlepal.domains.message.domain.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 消息域领域异常测试。 */
class MessageExceptionTestDomainException extends DomainException {

    MessageExceptionTestDomainException() {
        super("test");
    }

    @Test
    void shouldDeriveErrorCodeFromMessageNotFoundException() {
        MessageNotFoundExceptionDomainException ex = new MessageNotFoundExceptionDomainException("msg-1");
        TestIo.input("messageId", "msg-1");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("MessageNotFound", ex.getErrorCode());
        assertEquals("消息不存在: msg-1", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromCommentNotFoundException() {
        CommentNotFoundExceptionDomainException ex = new CommentNotFoundExceptionDomainException("cmt-1");
        TestIo.input("commentId", "cmt-1");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("CommentNotFound", ex.getErrorCode());
        assertEquals("评论不存在: cmt-1", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidNestedReplyException() {
        InvalidNestedReplyExceptionDomainException ex = new InvalidNestedReplyExceptionDomainException("回复目标已是一级回复");
        TestIo.input("message", "回复目标已是一级回复");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InvalidNestedReply", ex.getErrorCode());
        assertEquals("回复目标已是一级回复", ex.getMessage());
    }

    @Test
    void shouldBeRuntimeException() {
        DomainException ex = new MessageNotFoundExceptionDomainException("msg-2");
        TestIo.input("messageId", "msg-2");
        TestIo.output("isRuntimeException", ex instanceof RuntimeException);
        assertInstanceOf(RuntimeException.class, ex);
        assertInstanceOf(DomainException.class, ex);
    }

}
