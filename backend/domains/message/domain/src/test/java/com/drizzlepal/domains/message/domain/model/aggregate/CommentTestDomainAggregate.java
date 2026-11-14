package com.drizzlepal.domains.message.domain.model.aggregate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

/** 评论聚合根测试。 */
class CommentTestDomainAggregate implements DomainAggregate {

    @Test
    void shouldConstructTopLevelCommentWithDefaults() {
        TestIo.input("commentId", "cmt-001");
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-001", "POST", "target-001", "user-1", null,
                "great post");
        TestIo.output("isTopLevel", comment.isTopLevel());
        assertEquals("cmt-001", comment.getId());
        assertEquals("POST", comment.getTargetType());
        assertEquals("target-001", comment.getTargetId());
        assertEquals("user-1", comment.getAuthorId());
        assertNull(comment.getParentId());
        assertEquals("great post", comment.getContent());
        assertEquals(Integer.valueOf(0), comment.getLikeCount());
        assertEquals("NORMAL", comment.getStatus());
        assertTrue(comment.isTopLevel());
    }

    @Test
    void shouldConstructReplyComment() {
        TestIo.input("parentId", "cmt-001");
        CommentDomainAggregate reply = new CommentDomainAggregate("cmt-002", "POST", "target-001", "user-2", "cmt-001",
                "reply");
        TestIo.output("parentId", reply.getParentId());
        assertEquals("cmt-001", reply.getParentId());
        assertFalse(reply.isTopLevel());
    }

    @Test
    void shouldExposeAllSetters() {
        TestIo.input("targetType", "ARTICLE");
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-003", "POST", "target-001", "user-1", null,
                "content");
        comment.setTargetType("ARTICLE");
        comment.setTargetId("target-002");
        comment.setAuthorId("user-9");
        comment.setParentId("cmt-001");
        comment.setContent("edited");
        comment.setStatus("HIDDEN");
        TestIo.output("status", comment.getStatus());
        assertEquals("ARTICLE", comment.getTargetType());
        assertEquals("target-002", comment.getTargetId());
        assertEquals("user-9", comment.getAuthorId());
        assertEquals("cmt-001", comment.getParentId());
        assertEquals("edited", comment.getContent());
        assertEquals("HIDDEN", comment.getStatus());
    }

    @Test
    void shouldUpdateContentWithValidValue() {
        TestIo.input("newContent", "new content");
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-004", "POST", "target-001", "user-1", null,
                "old content");
        comment.updateContent("new content");
        TestIo.output("content", comment.getContent());
        assertEquals("new content", comment.getContent());
    }

    @Test
    void shouldRejectNullContent() {
        TestIo.input("newContent", (Object) null);
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-005", "POST", "target-001", "user-1", null,
                "old content");
        TestIo.output("exceptionClass", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> comment.updateContent(null));
        assertEquals("old content", comment.getContent());
    }

    @Test
    void shouldRejectBlankContent() {
        TestIo.input("newContent", "   ");
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-006", "POST", "target-001", "user-1", null,
                "old content");
        TestIo.output("exceptionClass", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> comment.updateContent("   "));
        assertEquals("old content", comment.getContent());
    }

    @Test
    void shouldLikeAndUnlike() {
        TestIo.input("likeTimes", 2);
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-007", "POST", "target-001", "user-1", null,
                "content");
        comment.like();
        comment.like();
        assertEquals(Integer.valueOf(2), comment.getLikeCount());
        comment.unlike();
        assertEquals(Integer.valueOf(1), comment.getLikeCount());
        comment.unlike();
        TestIo.output("likeCount", comment.getLikeCount());
        assertEquals(Integer.valueOf(0), comment.getLikeCount());
    }

    @Test
    void shouldRestoreLikeCountForPersistence() {
        TestIo.input("likeCount", 7);
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-010", "POST", "target-001", "user-1", null,
                "content");
        comment.restoreLikeCount(7);
        TestIo.output("likeCount", comment.getLikeCount());
        assertEquals(Integer.valueOf(7), comment.getLikeCount());
        comment.restoreLikeCount(null);
        assertEquals(Integer.valueOf(0), comment.getLikeCount());
    }

    @Test
    void shouldIgnoreUnlikeWhenCountIsZero() {
        TestIo.input("likeCount", 0);
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-008", "POST", "target-001", "user-1", null,
                "content");
        comment.unlike();
        TestIo.output("likeCount", comment.getLikeCount());
        assertEquals(Integer.valueOf(0), comment.getLikeCount());
    }

    @Test
    void shouldChangeStatusViaPublishHideRestore() {
        TestIo.input("action", "publish");
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-009", "POST", "target-001", "user-1", null,
                "content");
        comment.publish();
        assertEquals("PUBLISHED", comment.getStatus());
        comment.hide();
        assertEquals("HIDDEN", comment.getStatus());
        comment.restore();
        TestIo.output("status", comment.getStatus());
        assertEquals("NORMAL", comment.getStatus());
    }

    @Test
    void shouldDetectTopLevelAndNestedParent() {
        TestIo.input("scenario", "parent-null-topLevel-nested");
        CommentDomainAggregate topLevel = new CommentDomainAggregate("cmt-010", "POST", "target-001", "user-1", null,
                "top");
        CommentDomainAggregate nestedReply = new CommentDomainAggregate("cmt-011", "POST", "target-001", "user-2",
                "cmt-010", "reply");
        TestIo.output("isParentAlreadyNested", nestedReply.isParentAlreadyNested(topLevel));
        assertFalse(topLevel.isParentAlreadyNested(null));
        assertFalse(nestedReply.isParentAlreadyNested(topLevel));
        assertTrue(nestedReply.isParentAlreadyNested(nestedReply));
    }

}
