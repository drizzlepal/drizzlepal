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

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.message.application.dto.CommentCreateAppDto;
import com.drizzlepal.domains.message.application.dto.CommentAppDto;
import com.drizzlepal.domains.message.application.dto.CommentPageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageAppDto;
import com.drizzlepal.domains.message.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageReadAllAppDto;
import com.drizzlepal.domains.message.application.dto.ReadAllAppDto;
import com.drizzlepal.domains.message.application.service.MessageAppService;
import com.drizzlepal.domains.message.infrastructure.controller.MessageInfraController;
import com.drizzlepal.domains.message.infrastructure.controller.request.CommentCreateInfraRequest;

/** MessageInfraController 测试。 */
class MessageControllerTest {

    @Test
    void testListMessages() {
        MessageAppService messageService = mock(MessageAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        PageResult<MessageAppDto> pageResult = new PageResult<>(List.of(), 0L, 1, 20);
        when(messageService.listMessages(any(MessagePageAppDto.class), eq("user-1"))).thenReturn(pageResult);

        MessageInfraController controller = new MessageInfraController(messageService, tokenContextProvider);

        ResponseEntity<PageResult<MessageAppDto>> response = controller.listMessages(1, 20, false, null);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(0, response.getBody().getRecords().size());
    }

    @Test
    void testMarkRead() {
        MessageAppService messageService = mock(MessageAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        MessageAppDto dto = new MessageAppDto("msg-1", "user-1", "user-2", "hello", "SYSTEM", true, null,
                LocalDateTime.now());
        when(messageService.markRead(eq("msg-1"), eq("user-1"))).thenReturn(dto);

        MessageInfraController controller = new MessageInfraController(messageService, tokenContextProvider);

        ResponseEntity<MessageAppDto> response = controller.markRead("msg-1");

        assertEquals(200, response.getStatusCode().value());
        assertEquals(true, response.getBody().getReadStatus());
    }

    @Test
    void testMarkReadNoUser() {
        MessageAppService messageService = mock(MessageAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());

        MessageInfraController controller = new MessageInfraController(messageService, tokenContextProvider);

        assertThrows(AccessDeniedException.class, () -> controller.markRead("msg-1"));
    }

    @Test
    void testMarkAllRead() {
        MessageAppService messageService = mock(MessageAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        ReadAllAppDto result = new ReadAllAppDto(true, 3);
        when(messageService.markAllRead(any(MessageReadAllAppDto.class), eq("user-1"))).thenReturn(result);

        MessageInfraController controller = new MessageInfraController(messageService, tokenContextProvider);

        ResponseEntity<ReadAllAppDto> response = controller.markAllRead(List.of("msg-1", "msg-2"));

        assertEquals(200, response.getStatusCode().value());
        assertEquals(true, response.getBody().isSuccess());
        assertEquals(3, response.getBody().getProcessedCount());
    }

    @Test
    void testMarkAllReadNoBody() {
        MessageAppService messageService = mock(MessageAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        ReadAllAppDto result = new ReadAllAppDto(true, 5);
        when(messageService.markAllRead(any(MessageReadAllAppDto.class), eq("user-1"))).thenReturn(result);

        MessageInfraController controller = new MessageInfraController(messageService, tokenContextProvider);

        ResponseEntity<ReadAllAppDto> response = controller.markAllRead(null);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(5, response.getBody().getProcessedCount());
    }

    @Test
    void testListComments() {
        MessageAppService messageService = mock(MessageAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        PageResult<CommentAppDto> pageResult = new PageResult<>(List.of(), 0L, 1, 20);
        when(messageService.listComments(any(CommentPageAppDto.class))).thenReturn(pageResult);

        MessageInfraController controller = new MessageInfraController(messageService, tokenContextProvider);

        ResponseEntity<PageResult<CommentAppDto>> response = controller.listComments("POST", "target-1", 1, 20);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
    }

    @Test
    void testCreateComment() {
        MessageAppService messageService = mock(MessageAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        CommentAppDto dto = new CommentAppDto("cmt-1", "POST", "target-1", "user-1", "user-1", null, "great", 0, "NORMAL",
                LocalDateTime.now(), List.of());
        CommentCreateInfraRequest request = new CommentCreateInfraRequest("POST", "target-1", null, "great");
        CommentCreateAppDto cmd = new CommentCreateAppDto("POST", "target-1", null, "great");
        when(messageService.createComment(any(CommentCreateAppDto.class), eq("user-1"))).thenReturn(dto);

        MessageInfraController controller = new MessageInfraController(messageService, tokenContextProvider);

        ResponseEntity<CommentAppDto> response = controller.createComment(request);

        assertEquals(201, response.getStatusCode().value());
        assertEquals("great", response.getBody().getContent());
    }

    @Test
    void testDeleteComment() {
        MessageAppService messageService = mock(MessageAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        MessageInfraController controller = new MessageInfraController(messageService, tokenContextProvider);

        ResponseEntity<Void> response = controller.deleteComment("cmt-1");

        assertEquals(204, response.getStatusCode().value());
    }

    @Test
    void testDeleteCommentNoUser() {
        MessageAppService messageService = mock(MessageAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());

        MessageInfraController controller = new MessageInfraController(messageService, tokenContextProvider);

        assertThrows(AccessDeniedException.class, () -> controller.deleteComment("cmt-1"));
    }

    @Test
    void testCommentCreateRequestValidation() {
        // 所有必填字段为空
        CommentCreateInfraRequest request = new CommentCreateInfraRequest("", "", null, "");
        assertThrows(AccessDeniedException.class, request::validate);
    }

    @Test
    void testCommentCreateRequestValid() {
        CommentCreateInfraRequest request = new CommentCreateInfraRequest("POST", "target-1", null, "great post");
        request.validate(); // 不应抛出
    }

}
