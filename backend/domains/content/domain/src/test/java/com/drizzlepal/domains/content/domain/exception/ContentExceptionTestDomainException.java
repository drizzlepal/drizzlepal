package com.drizzlepal.domains.content.domain.exception;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 内容领域异常测试：覆盖各领域异常的错误码派生与消息构造。
 */
class ContentExceptionTestDomainException extends DomainException {

    ContentExceptionTestDomainException() {
        super("test");
    }

    @Test
    void shouldDeriveErrorCodeFromContentNotFoundException() {
        DomainException ex = new ContentNotFoundExceptionDomainException("content-1");
        TestIo.input("contentId", "content-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ContentNotFound", ex.getErrorCode());
        assertEquals("内容不存在: content-1", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromContentNotPublishedException() {
        DomainException ex = new ContentNotPublishedExceptionDomainException("content-2");
        TestIo.input("contentId", "content-2");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ContentNotPublished", ex.getErrorCode());
        assertEquals("内容未发布，无法创建分享链接: content-2", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromContentTagNotFoundException() {
        DomainException ex = new ContentTagNotFoundExceptionDomainException("tag-1");
        TestIo.input("tagId", "tag-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ContentTagNotFound", ex.getErrorCode());
        assertEquals("内容引用的标签不存在: tag-1", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromContentAttachmentNotFoundException() {
        DomainException ex = new ContentAttachmentNotFoundExceptionDomainException("attachment-1");
        TestIo.input("attachmentId", "attachment-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ContentAttachmentNotFound", ex.getErrorCode());
        assertEquals("内容附件不存在: attachment-1", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromContentShareExpiredException() {
        DomainException ex = new ContentShareExpiredExceptionDomainException("token-1");
        TestIo.input("token", "token-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ContentShareExpired", ex.getErrorCode());
        assertEquals("分享链接已过期: token-1", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromContentShareNotFoundException() {
        DomainException ex = new ContentShareNotFoundExceptionDomainException("token-2");
        TestIo.input("token", "token-2");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ContentShareNotFound", ex.getErrorCode());
        assertEquals("分享链接不存在或已失效: token-2", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromContentRevisionNotFoundException() {
        DomainException ex = new ContentRevisionNotFoundExceptionDomainException("content-3", 2);
        TestIo.input("contentId", "content-3");
        TestIo.input("revNo", 2);
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ContentRevisionNotFound", ex.getErrorCode());
        assertEquals("内容修订版本不存在: content-3 版本 2", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromContentBodyNotAllowedException() {
        DomainException ex = new ContentBodyNotAllowedExceptionDomainException("类型不支持正文");
        TestIo.input("message", "类型不支持正文");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ContentBodyNotAllowed", ex.getErrorCode());
        assertEquals("类型不支持正文", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromContentNotBelongToUserException() {
        DomainException ex = new ContentNotBelongToUserExceptionDomainException("content-4");
        TestIo.input("contentId", "content-4");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ContentNotBelongToUser", ex.getErrorCode());
        assertEquals("内容不属于当前用户: content-4", ex.getMessage());
    }

    @Test
    void shouldBeRuntimeException() {
        DomainException ex = new ContentNotFoundExceptionDomainException("content-5");
        TestIo.input("contentId", "content-5");
        TestIo.output("isRuntimeException", ex instanceof RuntimeException);
        assertInstanceOf(RuntimeException.class, ex);
    }

}
