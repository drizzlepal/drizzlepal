package com.drizzlepal.domains.message.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.message.application.dto.CommentAppDto;
import com.drizzlepal.domains.message.application.dto.CommentCreateAppDto;
import com.drizzlepal.domains.message.application.dto.CommentPageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageAppDto;
import com.drizzlepal.domains.message.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageReadAllAppDto;
import com.drizzlepal.domains.message.application.dto.ReadAllAppDto;
import com.drizzlepal.domains.message.domain.exception.CommentNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.exception.InvalidNestedReplyExceptionDomainException;
import com.drizzlepal.domains.message.domain.exception.MessageNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.message.domain.repository.CommentLikeDomainRepository;
import com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository;
import com.drizzlepal.domains.message.domain.repository.MessageRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.service.DomainService;

/**
 * MessageAppService 覆盖率缺口补齐：父评论不存在、删除不存在、按 ID 批量查找非空、
 * markAllRead 指定 ID 路径下的未找到/无权限、listMessages readStatus 为 null。
 */
class MessageAppServiceGapDomainServiceTest implements DomainService {

    private static MessageAppServiceImpl newService(MessageRepositoryDomainRepository messageRepository,
            CommentRepositoryDomainRepository commentRepository,
            CommentLikeDomainRepository commentLikeRepository) {
        return new MessageAppServiceImpl(messageRepository, commentRepository, commentLikeRepository,
                userIds -> Map.of());
    }

    private static class FakeMessageRepository implements MessageRepositoryDomainRepository {
        private Optional<MessageDomainAggregate> found = Optional.empty();
        private int markReadResult = 1;
        private int markAllReadResult = 5;

        @Override
        public MessageDomainAggregate save(MessageDomainAggregate message) {
            return message;
        }

        @Override
        public Optional<MessageDomainAggregate> findById(String id) {
            return found;
        }

        @Override
        public List<MessageDomainAggregate> findByReceiverId(String receiverId, Boolean readStatus, String relatedId,
                int offset, int limit) {
            List<MessageDomainAggregate> list = new ArrayList<>();
            if (found.isPresent()) {
                list.add(found.get());
            }
            return list;
        }

        @Override
        public long countByReceiverId(String receiverId, Boolean readStatus, String relatedId) {
            return found.isPresent() ? 1L : 0L;
        }

        @Override
        public long countUnreadByReceiverId(String receiverId) {
            return 0L;
        }

        @Override
        public int markReadById(String messageId, String receiverId) {
            return markReadResult;
        }

        @Override
        public int markAllReadByReceiverId(String receiverId) {
            return markAllReadResult;
        }

        @Override
        public void deleteById(String id) {
        }

        void setFound(Optional<MessageDomainAggregate> found) {
            this.found = found;
        }

        void setMarkReadResult(int markReadResult) {
            this.markReadResult = markReadResult;
        }

        void setMarkAllReadResult(int markAllReadResult) {
            this.markAllReadResult = markAllReadResult;
        }
    }

    private static class FakeCommentRepository implements CommentRepositoryDomainRepository {
        private Optional<CommentDomainAggregate> found = Optional.empty();

        @Override
        public CommentDomainAggregate save(CommentDomainAggregate comment) {
            return comment;
        }

        @Override
        public Optional<CommentDomainAggregate> findById(String id) {
            return found;
        }

        @Override
        public List<CommentDomainAggregate> findByTarget(String targetType, String targetId, int offset, int limit) {
            return List.of();
        }

        @Override
        public long countByTarget(String targetType, String targetId) {
            return 0;
        }

        @Override
        public List<CommentDomainAggregate> findChildrenByParentId(String parentId) {
            return List.of();
        }

        @Override
        public void deleteById(String id) {
        }

        @Override
        public List<CommentDomainAggregate> findTopLevelByTarget(String targetType, String targetId, int offset,
                int limit) {
            return List.of();
        }

        @Override
        public long countTopLevelByTarget(String targetType, String targetId) {
            return 0;
        }

        void setFound(Optional<CommentDomainAggregate> found) {
            this.found = found;
        }
    }

    private static class FakeCommentLikeRepository implements CommentLikeDomainRepository {
        private boolean liked = false;

        @Override
        public boolean existsByCommentIdAndUserId(String commentId, String userId) {
            return liked;
        }

        @Override
        public void save(String commentId, String userId) {
            liked = true;
        }

        @Override
        public void deleteByCommentIdAndUserId(String commentId, String userId) {
            liked = false;
        }

        @Override
        public long countByCommentId(String commentId) {
            return liked ? 1L : 0L;
        }

        void setLiked(boolean liked) {
            this.liked = liked;
        }
    }

    @Test
    void testCreateCommentParentNotFound() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        crepo.setFound(Optional.empty());
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        CommentCreateAppDto cmd = new CommentCreateAppDto("POST", "target-1", "missing-parent", "reply");
        TestIo.input("parentId", "missing-parent");
        TestIo.output("exception", CommentNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(CommentNotFoundExceptionDomainException.class,
                () -> service.createComment(cmd, "user-1"));
    }

    @Test
    void testDeleteCommentNotFound() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        crepo.setFound(Optional.empty());
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        TestIo.input("commentId", "c-999");
        TestIo.output("exception", CommentNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(CommentNotFoundExceptionDomainException.class,
                () -> service.deleteComment("c-999", "user-1"));
    }

    @Test
    void testFindCommentsByIdsWithResults() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        CommentDomainAggregate comment = new CommentDomainAggregate("c-1", "POST", "target-1", "user-1", null,
                "content");
        crepo.setFound(Optional.of(comment));
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        TestIo.input("commentIds", List.of("c-1"));
        List<CommentAppDto> result = service.findCommentsByIds(List.of("c-1"));
        TestIo.output("count", result.size());
        assertEquals(1, result.size());
        assertEquals("c-1", result.get(0).getId());
    }

    @Test
    void testMarkAllReadByIdsMessageNotFound() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        mrepo.setFound(Optional.empty());
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        MessageReadAllAppDto cmd = new MessageReadAllAppDto(List.of("m-missing"));
        TestIo.input("messageIds", List.of("m-missing"));
        TestIo.output("exception", MessageNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(MessageNotFoundExceptionDomainException.class,
                () -> service.markAllRead(cmd, "user-1"));
    }

    @Test
    void testMarkAllReadByIdsAccessDenied() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        MessageDomainAggregate owned = new MessageDomainAggregate("m-1", "t1", "r1", "owner-1", "content");
        mrepo.setFound(Optional.of(owned));
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        MessageReadAllAppDto cmd = new MessageReadAllAppDto(List.of("m-1"));
        TestIo.input("userId", "u2");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class,
                () -> service.markAllRead(cmd, "u2"));
    }

    @Test
    void testListMessagesReadStatusNull() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        MessageDomainAggregate message = new MessageDomainAggregate("msg-1", "user-1", "user-2", "hello", "SYSTEM");
        message.setReadStatus(true);
        mrepo.setFound(Optional.of(message));
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        TestIo.input("readStatus", (Object) null);
        PageResult<MessageAppDto> result =
                service.listMessages(new MessagePageAppDto(1, 20, null, null), "user-1");
        TestIo.output("recordCount", result.getRecords().size());
        assertEquals(1, result.getRecords().size());
        assertEquals(true, result.getRecords().get(0).getReadStatus());
    }

    @Test
    void testMarkReadByIdReturnsZero() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        MessageDomainAggregate message = new MessageDomainAggregate("msg-1", "user-1", "user-2", "hello", "SYSTEM");
        mrepo.setFound(Optional.of(message));
        mrepo.setMarkReadResult(0);
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        TestIo.input("messageId", "msg-1");
        TestIo.output("exception", MessageNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(MessageNotFoundExceptionDomainException.class, () -> service.markRead("msg-1", "user-1"));
    }

    @Test
    void testCreateCommentTopLevelReturnsDto() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        CommentDomainAggregate saved = new CommentDomainAggregate("c-1", "POST", "target-1", "user-1", null, "content");
        crepo.setFound(Optional.of(saved));
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        CommentCreateAppDto cmd = new CommentCreateAppDto("POST", "target-1", null, "great post");
        TestIo.input("authorId", "user-1");
        CommentAppDto dto = service.createComment(cmd, "user-1");
        TestIo.output("authorId", dto.getAuthorId());
        assertNotNull(dto);
        assertEquals("user-1", dto.getAuthorId());
        assertEquals("great post", dto.getContent());
        assertEquals(null, dto.getParentId());
        assertTrue(dto.getChildren().isEmpty());
    }

    @Test
    void testCreateCommentBlankParentId() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        CommentDomainAggregate saved = new CommentDomainAggregate("c-1", "POST", "target-1", "user-1", "", "content");
        crepo.setFound(Optional.of(saved));
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        // parentId 为空字符串（blank），!parentId.isBlank() 为 false，跳过父级校验
        CommentCreateAppDto cmd = new CommentCreateAppDto("POST", "target-1", "", "content");
        TestIo.input("parentId", (Object) "");
        CommentAppDto dto = service.createComment(cmd, "user-1");
        TestIo.output("parentId", dto.getParentId());
        assertNotNull(dto);
        assertEquals("", dto.getParentId());
    }

    @Test
    void testCreateCommentTopLevelParent() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        // 父评论是顶层（parentId 为 null），isTopLevel() 为 true，!parent.isTopLevel() 为 false
        CommentDomainAggregate parent = new CommentDomainAggregate("parent-1", "POST", "target-1", "user-1", null, "top");
        crepo.setFound(Optional.of(parent));
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        CommentCreateAppDto cmd = new CommentCreateAppDto("POST", "target-1", "parent-1", "reply");
        TestIo.input("parentId", "parent-1");
        CommentAppDto dto = service.createComment(cmd, "user-2");
        TestIo.output("parentId", dto.getParentId());
        assertNotNull(dto);
        assertEquals("parent-1", dto.getParentId());
    }

    @Test
    void testMarkAllReadEmptyList() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        // messageIds 为空列表（非 null），!cmd.getMessageIds().isEmpty() 为 false，走 else 分支
        mrepo.setMarkAllReadResult(3);
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        MessageReadAllAppDto cmd = new MessageReadAllAppDto(List.of());
        TestIo.input("messageIds", List.of());
        ReadAllAppDto result = service.markAllRead(cmd, "u1");
        TestIo.output("count", result.getProcessedCount());
        assertEquals(3, result.getProcessedCount());
        assertEquals(true, result.isSuccess());
    }

    @Test
    void testFindCommentsByIdsEmptyChildren() {
        FakeMessageRepository mrepo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        CommentDomainAggregate comment = new CommentDomainAggregate("c-1", "POST", "target-1", "user-1", null, "content");
        crepo.setFound(Optional.of(comment));
        MessageAppServiceImpl service = newService(mrepo, crepo, new FakeCommentLikeRepository());

        TestIo.input("commentIds", List.of("c-1"));
        List<CommentAppDto> result = service.findCommentsByIds(List.of("c-1"));
        TestIo.output("count", result.size());
        assertEquals(1, result.size());
        assertEquals("c-1", result.get(0).getId());
        assertTrue(result.get(0).getChildren().isEmpty());
    }
}
