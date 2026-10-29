package com.drizzlepal.domains.message.application.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.message.application.dto.CommentCreateCmd;
import com.drizzlepal.domains.message.application.dto.CommentDTO;
import com.drizzlepal.domains.message.application.dto.CommentPageQuery;
import com.drizzlepal.domains.message.application.dto.MessageDTO;
import com.drizzlepal.domains.message.application.dto.MessagePageQuery;
import com.drizzlepal.domains.message.application.dto.MessageReadAllCmd;
import com.drizzlepal.domains.message.application.dto.ReadAllResult;
import com.drizzlepal.domains.message.application.service.MessageServiceImpl;
import com.drizzlepal.domains.message.domain.exception.CommentNotFoundException;
import com.drizzlepal.domains.message.domain.exception.InvalidNestedReplyException;
import com.drizzlepal.domains.message.domain.exception.MessageNotFoundException;
import com.drizzlepal.domains.message.domain.model.aggregate.Comment;
import com.drizzlepal.domains.message.domain.model.aggregate.Message;
import com.drizzlepal.domains.message.domain.repository.CommentRepository;
import com.drizzlepal.domains.message.domain.repository.MessageRepository;

/** MessageServiceImpl 测试。 */
@ExtendWith(MockitoExtension.class)
class MessageServiceImplTest {

    @Test
    void testListMessages() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        Message message = new Message("msg-1", "user-1", "user-2", "hello", "SYSTEM");
        message.setReadStatus(false);
        when(messageRepository.findByReceiverId(eq("user-1"), eq(false), eq(null), eq(0), eq(20)))
                .thenReturn(List.of(message));
        when(messageRepository.countByReceiverId(eq("user-1"), eq(false), eq(null))).thenReturn(1L);

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        PageResult<MessageDTO> result = service.listMessages(new MessagePageQuery(1, 20, false, null), "user-1");

        assertEquals(1, result.getRecords().size());
        assertEquals(1L, result.getTotal());
        assertEquals("msg-1", result.getRecords().get(0).getId());
        assertEquals(false, result.getRecords().get(0).getReadStatus());
    }

    @Test
    void testMarkReadSuccess() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        Message message = new Message("msg-1", "user-1", "user-2", "hello", "SYSTEM");
        message.setReadStatus(false);
        when(messageRepository.findById("msg-1")).thenReturn(Optional.of(message));
        when(messageRepository.markReadById("msg-1", "user-1")).thenReturn(1);

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        MessageDTO dto = service.markRead("msg-1", "user-1");
        assertEquals(true, dto.getReadStatus());
    }

    @Test
    void testMarkReadNotFound() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        when(messageRepository.findById("msg-999")).thenReturn(Optional.empty());

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        assertThrows(MessageNotFoundException.class, () -> service.markRead("msg-999", "user-1"));
    }

    @Test
    void testMarkReadAccessDenied() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        Message message = new Message("msg-1", "user-1", "user-2", "hello", "SYSTEM");
        when(messageRepository.findById("msg-1")).thenReturn(Optional.of(message));

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        assertThrows(AccessDeniedException.class, () -> service.markRead("msg-1", "user-2"));
    }

    @Test
    void testMarkAllRead() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        when(messageRepository.markAllReadByReceiverId("user-1")).thenReturn(5);

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        ReadAllResult result = service.markAllRead(new MessageReadAllCmd(null), "user-1");
        assertEquals(true, result.isSuccess());
        assertEquals(5, result.getProcessedCount());
    }

    @Test
    void testCreateCommentTopLevel() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        CommentCreateCmd cmd = new CommentCreateCmd("POST", "target-1", null, "great post");
        Comment comment = new Comment("cmt-1", "POST", "target-1", "user-1", null, "great post");
        when(commentRepository.save(any(Comment.class))).thenReturn(comment);

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        CommentDTO dto = service.createComment(cmd, "user-1");
        assertEquals("great post", dto.getContent());
        assertEquals("user-1", dto.getAuthorId());
        assertEquals(null, dto.getParentId());
    }

    @Test
    void testCreateCommentInvalidNested() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        Comment parent = new Comment("parent-1", "POST", "target-1", "user-1", "top-1", "already nested");
        CommentCreateCmd cmd = new CommentCreateCmd("POST", "target-1", "parent-1", "deep reply");
        when(commentRepository.findById("parent-1")).thenReturn(Optional.of(parent));

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        assertThrows(InvalidNestedReplyException.class, () -> service.createComment(cmd, "user-2"));
    }

    @Test
    void testCreateCommentParentNotFound() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        CommentCreateCmd cmd = new CommentCreateCmd("POST", "target-1", "missing-parent", "reply");
        when(commentRepository.findById("missing-parent")).thenReturn(Optional.empty());

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        assertThrows(CommentNotFoundException.class, () -> service.createComment(cmd, "user-2"));
    }

    @Test
    void testDeleteCommentSuccess() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        Comment comment = new Comment("cmt-1", "POST", "target-1", "user-1", null, "content");
        when(commentRepository.findById("cmt-1")).thenReturn(Optional.of(comment));

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        service.deleteComment("cmt-1", "user-1");
    }

    @Test
    void testDeleteCommentAccessDenied() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        Comment comment = new Comment("cmt-1", "POST", "target-1", "user-1", null, "content");
        when(commentRepository.findById("cmt-1")).thenReturn(Optional.of(comment));

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        assertThrows(AccessDeniedException.class, () -> service.deleteComment("cmt-1", "user-2"));
    }

    @Test
    void testDeleteCommentNotFound() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        when(commentRepository.findById("cmt-999")).thenReturn(Optional.empty());

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        assertThrows(CommentNotFoundException.class, () -> service.deleteComment("cmt-999", "user-1"));
    }

    @Test
    void testListCommentsWithChildren() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        Comment top = new Comment("top-1", "POST", "target-1", "user-1", null, "top comment");
        Comment child = new Comment("child-1", "POST", "target-1", "user-2", "top-1", "reply");
        when(commentRepository.findTopLevelByTarget(eq("POST"), eq("target-1"), eq(0), eq(20)))
                .thenReturn(List.of(top));
        when(commentRepository.countTopLevelByTarget(eq("POST"), eq("target-1"))).thenReturn(1L);
        when(commentRepository.findChildrenByParentId(eq("top-1"))).thenReturn(List.of(child));

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        PageResult<CommentDTO> result = service.listComments(new CommentPageQuery("POST", "target-1", 1, 20));
        assertEquals(1, result.getRecords().size());
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getRecords().get(0).getChildren().size());
    }

    @Test
    void testListCommentsTotalIsTopLevelCount() {
        // total 应为顶层评论数，不包含子回复
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        Comment top = new Comment("top-1", "POST", "target-1", "user-1", null, "top comment");
        when(commentRepository.findTopLevelByTarget(eq("POST"), eq("target-1"), eq(0), eq(20)))
                .thenReturn(List.of(top));
        // 数据库中有 1 条顶层 + 3 条子回复，total 应为 1（顶层数），而非 4
        when(commentRepository.countTopLevelByTarget(eq("POST"), eq("target-1"))).thenReturn(1L);
        when(commentRepository.findChildrenByParentId(eq("top-1"))).thenReturn(List.of());

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        PageResult<CommentDTO> result = service.listComments(new CommentPageQuery("POST", "target-1", 1, 20));
        assertEquals(1, result.getRecords().size());
        assertEquals(1L, result.getTotal());
    }

    @Test
    void testFindCommentsByIdsEmpty() {
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);

        assertEquals(0, service.findCommentsByIds(List.of()).size());
        assertEquals(0, service.findCommentsByIds(null).size());
    }

    @Test
    void testNullTokenContextProvider() {
        // 验证构造时不依赖 TokenContextProvider（由仓储层注入）
        MessageRepository messageRepository = mock(MessageRepository.class);
        CommentRepository commentRepository = mock(CommentRepository.class);

        MessageServiceImpl service = new MessageServiceImpl(messageRepository, commentRepository);
        assertNotNull(service);
    }

}
