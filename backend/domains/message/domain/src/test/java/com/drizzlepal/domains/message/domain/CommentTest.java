package com.drizzlepal.domains.message.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.message.domain.exception.CommentNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;

/** 评论聚合根测试。 */
class CommentTest {

    @Test
    void testCommentNotFoundExceptionIsDomain() {
        CommentNotFoundExceptionDomainException ex = new CommentNotFoundExceptionDomainException("cmt-999");
        assertInstanceOf(DomainException.class, ex);
        assertInstanceOf(RuntimeException.class, ex);
    }

    @Test
    void testCreateTopLevelComment() {
        TestIo.input("targetType", "POST");
        TestIo.input("targetId", "target-001");
        TestIo.input("authorId", "user-1");
        TestIo.input("content", "great post");

        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-001", "POST", "target-001", "user-1", null,
                "great post");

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
        CommentDomainAggregate parent = new CommentDomainAggregate("parent-001", "POST", "target-001", "user-1", null,
                "parent comment");
        CommentDomainAggregate reply = new CommentDomainAggregate("cmt-002", "POST", "target-001", "user-2",
                "parent-001", "reply");

        assertFalse(reply.isTopLevel());
        assertEquals("parent-001", reply.getParentId());
        assertTrue(parent.isTopLevel());
        assertFalse(reply.isParentAlreadyNested(parent));
    }

    @Test
    void testParentAlreadyNested() {
        CommentDomainAggregate topLevel = new CommentDomainAggregate("top-001", "POST", "target-001", "user-1", null,
                "top");
        CommentDomainAggregate nestedReply = new CommentDomainAggregate("nested-001", "POST", "target-001", "user-2",
                "top-001", "nested");

        assertFalse(topLevel.isTopLevel() == false);
        assertFalse(nestedReply.isParentAlreadyNested(topLevel));
    }

    private void assertNullParent(CommentDomainAggregate comment) {
        assertEquals(null, comment.getParentId());
    }

}
