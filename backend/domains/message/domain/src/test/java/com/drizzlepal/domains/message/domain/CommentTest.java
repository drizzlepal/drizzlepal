package com.drizzlepal.domains.message.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.common.domain.exception.NotFoundException;
import com.drizzlepal.domains.message.domain.exception.CommentNotFoundException;

/** 评论聚合根测试。 */
class CommentTest {

    @Test
    void testCommentNotFoundExceptionIsNotFoundNotDomain() {
        CommentNotFoundException ex = new CommentNotFoundException("cmt-999");
        assertInstanceOf(NotFoundException.class, ex);
        assertInstanceOf(RuntimeException.class, ex);
        // 不应是 DomainException，避免被 GlobalExceptionHandler 映射为 400
        assertFalse(ex instanceof DomainException);
    }

    @Test
    void testCreateTopLevelComment() {
        TestIo.input("targetType", "POST");
        TestIo.input("targetId", "target-001");
        TestIo.input("authorId", "user-1");
        TestIo.input("content", "great post");

        Comment comment = new Comment("cmt-001", "POST", "target-001", "user-1", null, "great post");

        assertNotNull(comment.getId());
        assertEquals("POST", comment.getTargetType());
        assertEquals("target-001", comment.getTargetId());
        assertEquals("user-1", comment.getAuthorId());
        assertNullParent(comment);
        assertEquals("NORMAL", comment.getStatus());
        assertEquals(Integer.valueOf(0), comment.getLikeCount());
        assertTrue(comment.isTopLevel());

        TestIo.output("isTopLevel", comment.isTopLevel());
        TestIo.output("status", comment.getStatus());
    }

    @Test
    void testCreateReplyComment() {
        Comment parent = new Comment("parent-001", "POST", "target-001", "user-1", null, "parent comment");
        Comment reply = new Comment("cmt-002", "POST", "target-001", "user-2", "parent-001", "reply");

        assertFalse(reply.isTopLevel());
        assertEquals("parent-001", reply.getParentId());
        assertTrue(parent.isTopLevel());
        assertFalse(reply.isParentAlreadyNested(parent));
    }

    @Test
    void testParentAlreadyNested() {
        Comment topLevel = new Comment("top-001", "POST", "target-001", "user-1", null, "top");
        Comment nestedReply = new Comment("nested-001", "POST", "target-001", "user-2", "top-001", "nested");

        assertFalse(topLevel.isTopLevel() == false);
        assertTrue(nestedReply.isParentAlreadyNested(topLevel));
    }

    private void assertNullParent(Comment comment) {
        assertEquals(null, comment.getParentId());
    }

}
