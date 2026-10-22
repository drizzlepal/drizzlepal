package com.drizzlepal.domains.message.infrastructure.controller.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.message.application.command.CommentCreateCmd;
import com.drizzlepal.domains.message.application.command.CommentPageQuery;
import com.drizzlepal.domains.message.application.command.MessagePageQuery;
import com.drizzlepal.domains.message.application.command.MessageReadAllCmd;
import com.drizzlepal.domains.message.infrastructure.controller.message.dto.CommentCreateRequest;
import com.drizzlepal.domains.message.application.result.CommentDTO;
import com.drizzlepal.domains.message.application.result.MessageDTO;
import com.drizzlepal.domains.message.application.result.ReadAllResult;
import com.drizzlepal.domains.message.application.service.MessageService;

/** MessageController 测试。 */
class MessageControllerTest {

    @Test
    void testListMessages() {
        MessageService messageService = mock(MessageService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        PageResult<MessageDTO> pageResult = new PageResult<>(List.of(), 0L, 1, 20);
        when(messageService.listMessages(any(MessagePageQuery.class), eq("user-1"))).thenReturn(pageResult);

        MessageController controller = new MessageController(messageService, tokenContextProvider);

        ResponseEntity<PageResult<MessageDTO>> response = controller.listMessages(1, 20, false, null);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(0, response.getBody().getRecords().size());
    }

    @Test
    void testMarkRead() {
        MessageService messageService = mock(MessageService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        MessageDTO dto = new MessageDTO("msg-1", "user-1", "user-2", "hello", "SYSTEM", true, null, LocalDateTime.now());
        when(messageService.markRead(eq("msg-1"), eq("user-1"))).thenReturn(dto);

        MessageController controller = new MessageController(messageService, tokenContextProvider);

        ResponseEntity<MessageDTO> response = controller.markRead("msg-1");

        assertEquals(200, response.getStatusCode().value());
        assertEquals(true, response.getBody().getReadStatus());
    }

    @Test
    void testMarkReadNoUser() {
        MessageService messageService = mock(MessageService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());

        MessageController controller = new MessageController(messageService, tokenContextProvider);

        assertThrows(AccessDeniedException.class, () -> controller.markRead("msg-1"));
    }

    @Test
    void testMarkAllRead() {
        MessageService messageService = mock(MessageService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        ReadAllResult result = new ReadAllResult(true, 3);
        when(messageService.markAllRead(any(MessageReadAllCmd.class), eq("user-1"))).thenReturn(result);

        MessageController controller = new MessageController(messageService, tokenContextProvider);

        ResponseEntity<ReadAllResult> response = controller.markAllRead(List.of("msg-1", "msg-2"));

        assertEquals(200, response.getStatusCode().value());
        assertEquals(true, response.getBody().isSuccess());
        assertEquals(3, response.getBody().getProcessedCount());
    }

    @Test
    void testMarkAllReadNoBody() {
        MessageService messageService = mock(MessageService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        ReadAllResult result = new ReadAllResult(true, 5);
        when(messageService.markAllRead(any(MessageReadAllCmd.class), eq("user-1"))).thenReturn(result);

        MessageController controller = new MessageController(messageService, tokenContextProvider);

        ResponseEntity<ReadAllResult> response = controller.markAllRead(null);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(5, response.getBody().getProcessedCount());
    }

    @Test
    void testListComments() {
        MessageService messageService = mock(MessageService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        PageResult<CommentDTO> pageResult = new PageResult<>(List.of(), 0L, 1, 20);
        when(messageService.listComments(any(CommentPageQuery.class))).thenReturn(pageResult);

        MessageController controller = new MessageController(messageService, tokenContextProvider);

        ResponseEntity<PageResult<CommentDTO>> response = controller.listComments("POST", "target-1", 1, 20);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
    }

    @Test
    void testCreateComment() {
        MessageService messageService = mock(MessageService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        CommentDTO dto = new CommentDTO("cmt-1", "POST", "target-1", "user-1", "user-1", null, "great", 0, "NORMAL",
                LocalDateTime.now(), List.of());
        CommentCreateCmd cmd = new CommentCreateCmd("POST", "target-1", null, "great");
        when(messageService.createComment(eq(cmd), eq("user-1"))).thenReturn(dto);

        MessageController controller = new MessageController(messageService, tokenContextProvider);

        ResponseEntity<CommentDTO> response = controller.createComment(cmd);

        assertEquals(201, response.getStatusCode().value());
        assertEquals("great", response.getBody().getContent());
    }

    @Test
    void testDeleteComment() {
        MessageService messageService = mock(MessageService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        MessageController controller = new MessageController(messageService, tokenContextProvider);

        ResponseEntity<Void> response = controller.deleteComment("cmt-1");

        assertEquals(204, response.getStatusCode().value());
    }

    @Test
    void testDeleteCommentNoUser() {
        MessageService messageService = mock(MessageService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());

        MessageController controller = new MessageController(messageService, tokenContextProvider);

        assertThrows(AccessDeniedException.class, () -> controller.deleteComment("cmt-1"));
    }

    @Test
    void testCommentCreateRequestValidation() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        // 所有必填字段为空
        CommentCreateRequest request = new CommentCreateRequest("", "", null, "");
        Set<ConstraintViolation<CommentCreateRequest>> violations = validator.validate(request);
        assertEquals(3, violations.size());
    }

    @Test
    void testCommentCreateRequestValid() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        CommentCreateRequest request = new CommentCreateRequest("POST", "target-1", null, "great post");
        Set<ConstraintViolation<CommentCreateRequest>> violations = validator.validate(request);
        assertEquals(0, violations.size());
    }

}
