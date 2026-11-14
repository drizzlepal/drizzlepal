package com.drizzlepal.domains.message.application.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.message.application.dto.CommentCreateAppDto;
import com.drizzlepal.domains.message.application.dto.CommentPageAppDto;
import com.drizzlepal.domains.message.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageReadAllAppDto;
import com.drizzlepal.domains.message.domain.exception.CommentNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.exception.InvalidNestedReplyExceptionDomainException;
import com.drizzlepal.domains.message.domain.exception.MessageNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository;
import com.drizzlepal.domains.message.domain.repository.MessageRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.service.DomainService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MessageAppServiceImplTest implements DomainService {

    private static class FakeMessageRepository implements MessageRepositoryDomainRepository {
        private Optional<MessageDomainAggregate> found = Optional.empty();
        private int markReadResult = 1;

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
            return List.of();
        }

        @Override
        public long countByReceiverId(String receiverId, Boolean readStatus, String relatedId) {
            return 0;
        }

        @Override
        public int markReadById(String messageId, String receiverId) {
            return markReadResult;
        }

        @Override
        public int markAllReadByReceiverId(String receiverId) {
            return 5;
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

    @Test
    void shouldListAndMarkRead() {
        FakeMessageRepository repo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        MessageAppServiceImpl service = new MessageAppServiceImpl(repo, crepo);
        repo.setFound(Optional.of(new MessageDomainAggregate("m-1", "u1", "r1", "content", "SYSTEM")));
        TestIo.input("userId", "u1");
        TestIo.output("total", service.listMessages(new MessagePageAppDto(1, 10, false, null), "u1").getTotal());
        assertEquals(0, service.listMessages(new MessagePageAppDto(1, 10, false, null), "u1").getTotal());
        repo.setMarkReadResult(1);
        TestIo.input("messageId", "m-1");
        TestIo.output("dto", service.markRead("m-1", "u1").getId());
        assertEquals("m-1", service.markRead("m-1", "u1").getId());
    }

    @Test
    void shouldThrowWhenMessageNotFoundOrNotReceiver() {
        FakeMessageRepository repo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        MessageAppServiceImpl service = new MessageAppServiceImpl(repo, crepo);
        repo.setFound(Optional.empty());
        TestIo.input("messageId", "m-1");
        TestIo.output("exception", MessageNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(MessageNotFoundExceptionDomainException.class, () -> service.markRead("m-1", "u1"));
        MessageDomainAggregate owned = new MessageDomainAggregate("m-1", "owner-1", "r1", "content", "type");
        repo.setFound(Optional.of(owned));
        TestIo.input("userId", "u2");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.markRead("m-1", "u2"));
        repo.setMarkReadResult(0);
        TestIo.output("exception2", MessageNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(MessageNotFoundExceptionDomainException.class, () -> service.markRead("m-1", "owner-1"));
    }

    @Test
    void shouldMarkAllRead() {
        FakeMessageRepository repo = new FakeMessageRepository();
        FakeCommentRepository crepo = new FakeCommentRepository();
        MessageAppServiceImpl service = new MessageAppServiceImpl(repo, crepo);
        MessageDomainAggregate m1 = new MessageDomainAggregate("m-1", "u1", "r1", "content", "type");
        m1.setReadStatus(false);
        MessageDomainAggregate m2 = new MessageDomainAggregate("m-2", "u1", "r1", "content", "type");
        m2.setReadStatus(false);
        repo.setFound(Optional.of(m1));
        MessageReadAllAppDto cmd = new MessageReadAllAppDto(List.of("m-1", "m-2"));
        TestIo.input("userId", "u1");
        TestIo.output("count", service.markAllRead(cmd, "u1").getProcessedCount());
        assertEquals(2, service.markAllRead(cmd, "u1").getProcessedCount());
        MessageReadAllAppDto emptyCmd = new MessageReadAllAppDto(null);
        TestIo.output("countAll", service.markAllRead(emptyCmd, "u1").getProcessedCount());
        assertEquals(5, service.markAllRead(emptyCmd, "u1").getProcessedCount());
    }

    @Test
    void shouldCreateAndDeleteComment() {
        FakeCommentRepository crepo = new FakeCommentRepository();
        FakeMessageRepository mrepo = new FakeMessageRepository();
        MessageAppServiceImpl service = new MessageAppServiceImpl(mrepo, crepo);
        CommentCreateAppDto cmd = new CommentCreateAppDto("targetType", "targetId", null, "content");
        TestIo.input("authorId", "author-1");
        TestIo.output("author", service.createComment(cmd, "author-1").getAuthorId());
        assertEquals("author-1", service.createComment(cmd, "author-1").getAuthorId());
        crepo.setFound(Optional.of(new CommentDomainAggregate("c-1", "tt", "tid", "author-1", null, "content")));
        service.deleteComment("c-1", "author-1");
        crepo.setFound(Optional.of(new CommentDomainAggregate("c-2", "tt", "tid", "other", null, "content")));
        TestIo.input("userId", "u2");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service.deleteComment("c-2", "u2"));
    }

    @Test
    void shouldThrowWhenCommentNotFoundOrNested() {
        FakeCommentRepository crepo = new FakeCommentRepository();
        FakeMessageRepository mrepo = new FakeMessageRepository();
        MessageAppServiceImpl service = new MessageAppServiceImpl(mrepo, crepo);
        crepo.setFound(Optional.empty());
        TestIo.input("commentId", "c-1");
        TestIo.output("exception", CommentNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(CommentNotFoundExceptionDomainException.class, () -> service.deleteComment("c-1", "u1"));
        CommentDomainAggregate nested = new CommentDomainAggregate("c-2", "tt", "tid", "author-1", "parent-1", "content");
        crepo.setFound(Optional.of(nested));
        CommentCreateAppDto nestedCmd = new CommentCreateAppDto("tt", "tid", "parent-1", "content");
        TestIo.input("parentId", "parent-1");
        TestIo.output("exception", InvalidNestedReplyExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidNestedReplyExceptionDomainException.class,
                () -> service.createComment(nestedCmd, "author-1"));
    }

    @Test
    void shouldListCommentsAndFindByIds() {
        FakeCommentRepository crepo = new FakeCommentRepository();
        FakeMessageRepository mrepo = new FakeMessageRepository();
        MessageAppServiceImpl service = new MessageAppServiceImpl(mrepo, crepo);
        TestIo.input("targetType", "tt");
        TestIo.output("total", service.listComments(new CommentPageAppDto("tt", "tid", 1, 10)).getTotal());
        assertEquals(0, service.listComments(new CommentPageAppDto("tt", "tid", 1, 10)).getTotal());
        assertEquals(0, service.findCommentsByIds(null).size());
        assertEquals(0, service.findCommentsByIds(List.of()).size());
    }

}
