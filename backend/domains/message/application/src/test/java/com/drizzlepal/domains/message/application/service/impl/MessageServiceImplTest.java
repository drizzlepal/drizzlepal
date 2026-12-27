package com.drizzlepal.domains.message.application.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.message.application.dto.CommentCreateAppDto;
import com.drizzlepal.domains.message.application.dto.CommentAppDto;
import com.drizzlepal.domains.message.application.dto.CommentPageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageAppDto;
import com.drizzlepal.domains.message.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageReadAllAppDto;
import com.drizzlepal.domains.message.application.dto.ReadAllAppDto;
import com.drizzlepal.domains.message.application.service.MessageAppServiceImpl;
import com.drizzlepal.domains.message.domain.exception.CommentNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.exception.InvalidNestedReplyExceptionDomainException;
import com.drizzlepal.domains.message.domain.exception.MessageNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.message.domain.port.CommentAuthorPortDomainPort;
import com.drizzlepal.domains.message.domain.repository.CommentLikeDomainRepository;
import com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository;
import com.drizzlepal.domains.message.domain.repository.MessageRepositoryDomainRepository;

/** MessageAppServiceImpl 测试。 */
@ExtendWith(MockitoExtension.class)
class MessageServiceImplTest {

    private static MessageAppServiceImpl newService(MessageRepositoryDomainRepository messageRepository,
            CommentRepositoryDomainRepository commentRepository,
            CommentLikeDomainRepository commentLikeRepository) {
        return new MessageAppServiceImpl(messageRepository, commentRepository, commentLikeRepository,
                userIds -> Map.of());
    }

    @Test
    void testListMessages() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        MessageDomainAggregate message = new MessageDomainAggregate("msg-1", "user-1", "user-2", "hello", "SYSTEM");
        message.setReadStatus(false);
        when(messageRepository.findByReceiverId(eq("user-1"), eq(false), eq(null), eq(0), eq(20)))
                .thenReturn(List.of(message));
        when(messageRepository.countByReceiverId(eq("user-1"), eq(false), eq(null))).thenReturn(1L);

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        PageResult<MessageAppDto> result = service.listMessages(new MessagePageAppDto(1, 20, false, null), "user-1");

        assertEquals(1, result.getRecords().size());
        assertEquals(1L, result.getTotal());
        assertEquals("msg-1", result.getRecords().get(0).getId());
        assertEquals(false, result.getRecords().get(0).getReadStatus());
    }

    @Test
    void testMarkReadSuccess() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        MessageDomainAggregate message = new MessageDomainAggregate("msg-1", "user-1", "user-2", "hello", "SYSTEM");
        message.setReadStatus(false);
        when(messageRepository.findById("msg-1")).thenReturn(Optional.of(message));
        when(messageRepository.markReadById("msg-1", "user-1")).thenReturn(1);

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        MessageAppDto dto = service.markRead("msg-1", "user-1");
        assertEquals(true, dto.getReadStatus());
    }

    @Test
    void testMarkReadNotFound() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        when(messageRepository.findById("msg-999")).thenReturn(Optional.empty());

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        assertThrows(MessageNotFoundExceptionDomainException.class, () -> service.markRead("msg-999", "user-1"));
    }

    @Test
    void testMarkReadAccessDenied() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        MessageDomainAggregate message = new MessageDomainAggregate("msg-1", "user-1", "user-2", "hello", "SYSTEM");
        when(messageRepository.findById("msg-1")).thenReturn(Optional.of(message));

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        assertThrows(AccessDeniedException.class, () -> service.markRead("msg-1", "user-2"));
    }

    @Test
    void testMarkAllRead() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        when(messageRepository.markAllReadByReceiverId("user-1")).thenReturn(5);

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        ReadAllAppDto result = service.markAllRead(new MessageReadAllAppDto(null), "user-1");
        assertEquals(true, result.isSuccess());
        assertEquals(5, result.getProcessedCount());
    }

    @Test
    void testCreateCommentTopLevel() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        CommentCreateAppDto cmd = new CommentCreateAppDto("POST", "target-1", null, "great post");
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-1", "POST", "target-1", "user-1", null,
                "great post");
        when(commentRepository.save(any(CommentDomainAggregate.class))).thenReturn(comment);

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        CommentAppDto dto = service.createComment(cmd, "user-1");
        assertEquals("great post", dto.getContent());
        assertEquals("user-1", dto.getAuthorId());
        assertEquals(null, dto.getParentId());
    }

    @Test
    void testCreateCommentInvalidNested() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        CommentDomainAggregate parent = new CommentDomainAggregate("parent-1", "POST", "target-1", "user-1", "top-1",
                "already nested");
        CommentCreateAppDto cmd = new CommentCreateAppDto("POST", "target-1", "parent-1", "deep reply");
        when(commentRepository.findById("parent-1")).thenReturn(Optional.of(parent));

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        assertThrows(InvalidNestedReplyExceptionDomainException.class, () -> service.createComment(cmd, "user-2"));
    }

    @Test
    void testCreateCommentParentNotFound() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        CommentCreateAppDto cmd = new CommentCreateAppDto("POST", "target-1", "missing-parent", "reply");
        when(commentRepository.findById("missing-parent")).thenReturn(Optional.empty());

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        assertThrows(CommentNotFoundExceptionDomainException.class, () -> service.createComment(cmd, "user-2"));
    }

    @Test
    void testDeleteCommentSuccess() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-1", "POST", "target-1", "user-1", null,
                "content");
        when(commentRepository.findById("cmt-1")).thenReturn(Optional.of(comment));

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        service.deleteComment("cmt-1", "user-1");
    }

    @Test
    void testDeleteCommentAccessDenied() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-1", "POST", "target-1", "user-1", null,
                "content");
        when(commentRepository.findById("cmt-1")).thenReturn(Optional.of(comment));

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        assertThrows(AccessDeniedException.class, () -> service.deleteComment("cmt-1", "user-2"));
    }

    @Test
    void testDeleteCommentNotFound() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        when(commentRepository.findById("cmt-999")).thenReturn(Optional.empty());

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        assertThrows(CommentNotFoundExceptionDomainException.class, () -> service.deleteComment("cmt-999", "user-1"));
    }

    @Test
    void testListCommentsWithChildren() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        CommentDomainAggregate top = new CommentDomainAggregate("top-1", "POST", "target-1", "user-1", null,
                "top comment");
        CommentDomainAggregate child = new CommentDomainAggregate("child-1", "POST", "target-1", "user-2", "top-1",
                "reply");
        when(commentRepository.findTopLevelByTarget(eq("POST"), eq("target-1"), eq(0), eq(20)))
                .thenReturn(List.of(top));
        when(commentRepository.countTopLevelByTarget(eq("POST"), eq("target-1"))).thenReturn(1L);
        when(commentRepository.findChildrenByParentId(eq("top-1"))).thenReturn(List.of(child));

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        PageResult<CommentAppDto> result = service.listComments(new CommentPageAppDto("POST", "target-1", 1, 20));
        assertEquals(1, result.getRecords().size());
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getRecords().get(0).getChildren().size());
    }

    @Test
    void testListCommentsTotalIsTopLevelCount() {
        // total 应为顶层评论数，不包含子回复
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        CommentDomainAggregate top = new CommentDomainAggregate("top-1", "POST", "target-1", "user-1", null,
                "top comment");
        when(commentRepository.findTopLevelByTarget(eq("POST"), eq("target-1"), eq(0), eq(20)))
                .thenReturn(List.of(top));
        // 数据库中有 1 条顶层 + 3 条子回复，total 应为 1（顶层数），而非 4
        when(commentRepository.countTopLevelByTarget(eq("POST"), eq("target-1"))).thenReturn(1L);
        when(commentRepository.findChildrenByParentId(eq("top-1"))).thenReturn(List.of());

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        PageResult<CommentAppDto> result = service.listComments(new CommentPageAppDto("POST", "target-1", 1, 20));
        assertEquals(1, result.getRecords().size());
        assertEquals(1L, result.getTotal());
    }

    @Test
    void testFindCommentsByIdsEmpty() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);

        assertEquals(0, service.findCommentsByIds(List.of()).size());
        assertEquals(0, service.findCommentsByIds(null).size());
    }

    @Test
    void testNullTokenContextProvider() {
        // 验证构造时不依赖 TokenContextProvider（由仓储层注入）
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);

        MessageAppServiceImpl service = newService(messageRepository, commentRepository, commentLikeRepository);
        assertNotNull(service);
    }


    @Test
    void testListCommentsResolvesAuthorNames() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);
        CommentAuthorPortDomainPort commentAuthorPort = mock(CommentAuthorPortDomainPort.class);

        CommentDomainAggregate top = new CommentDomainAggregate("top-1", "POST", "target-1", "user-1", null,
                "top comment");
        CommentDomainAggregate child = new CommentDomainAggregate("child-1", "POST", "target-1", "user-2", "top-1",
                "reply");
        when(commentRepository.findTopLevelByTarget(eq("POST"), eq("target-1"), eq(0), eq(20)))
                .thenReturn(List.of(top));
        when(commentRepository.countTopLevelByTarget(eq("POST"), eq("target-1"))).thenReturn(1L);
        when(commentRepository.findChildrenByParentId(eq("top-1"))).thenReturn(List.of(child));
        when(commentAuthorPort.displayNames(any())).thenReturn(Map.of("user-1", "张三", "user-2", "李四"));

        MessageAppServiceImpl service = new MessageAppServiceImpl(messageRepository, commentRepository,
                commentLikeRepository, commentAuthorPort);

        PageResult<CommentAppDto> result = service.listComments(new CommentPageAppDto("POST", "target-1", 1, 20));
        assertEquals("张三", result.getRecords().get(0).getAuthorName());
        assertEquals("李四", result.getRecords().get(0).getChildren().get(0).getAuthorName());
    }

    @Test
    void testCreateCommentResolvesAuthorName() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);
        CommentAuthorPortDomainPort commentAuthorPort = mock(CommentAuthorPortDomainPort.class);

        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-1", "POST", "target-1", "user-1", null,
                "great post");
        when(commentRepository.save(any(CommentDomainAggregate.class))).thenReturn(comment);
        when(commentAuthorPort.displayNames(any())).thenReturn(Map.of("user-1", "张三"));

        MessageAppServiceImpl service = new MessageAppServiceImpl(messageRepository, commentRepository,
                commentLikeRepository, commentAuthorPort);

        CommentAppDto dto = service.createComment(new CommentCreateAppDto("POST", "target-1", null, "great post"),
                "user-1");
        assertEquals("张三", dto.getAuthorName());
    }

    @Test
    void testListCommentsFallsBackToAuthorIdWhenNameMissing() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);
        CommentAuthorPortDomainPort commentAuthorPort = mock(CommentAuthorPortDomainPort.class);

        CommentDomainAggregate top = new CommentDomainAggregate("top-1", "POST", "target-1", "user-1", null,
                "top comment");
        when(commentRepository.findTopLevelByTarget(eq("POST"), eq("target-1"), eq(0), eq(20)))
                .thenReturn(List.of(top));
        when(commentRepository.countTopLevelByTarget(eq("POST"), eq("target-1"))).thenReturn(1L);
        when(commentRepository.findChildrenByParentId(eq("top-1"))).thenReturn(List.of());
        when(commentAuthorPort.displayNames(any())).thenReturn(Map.of());

        MessageAppServiceImpl service = new MessageAppServiceImpl(messageRepository, commentRepository,
                commentLikeRepository, commentAuthorPort);

        PageResult<CommentAppDto> result = service.listComments(new CommentPageAppDto("POST", "target-1", 1, 20));
        assertEquals("user-1", result.getRecords().get(0).getAuthorName());
    }

    @Test
    void testFindCommentsByIdsResolvesAuthorNameAndChildren() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);
        CommentAuthorPortDomainPort commentAuthorPort = mock(CommentAuthorPortDomainPort.class);

        CommentDomainAggregate top = new CommentDomainAggregate("top-1", "POST", "target-1", "user-1", null,
                "top comment");
        CommentDomainAggregate child = new CommentDomainAggregate("child-1", "POST", "target-1", "user-2", "top-1",
                "reply");
        when(commentRepository.findById("top-1")).thenReturn(Optional.of(top));
        when(commentRepository.findById("child-1")).thenReturn(Optional.of(child));
        when(commentAuthorPort.displayNames(any())).thenReturn(Map.of("user-1", "张三", "user-2", "李四"));

        MessageAppServiceImpl service = new MessageAppServiceImpl(messageRepository, commentRepository,
                commentLikeRepository, commentAuthorPort);

        List<CommentAppDto> result = service.findCommentsByIds(List.of("child-1", "top-1"));
        assertEquals(1, result.size());
        assertEquals("张三", result.get(0).getAuthorName());
        assertEquals(1, result.get(0).getChildren().size());
        assertEquals("李四", result.get(0).getChildren().get(0).getAuthorName());
    }

}
