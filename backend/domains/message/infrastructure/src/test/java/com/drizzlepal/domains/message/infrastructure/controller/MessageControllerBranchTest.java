package com.drizzlepal.domains.message.infrastructure.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.message.application.dto.CommentCreateAppDto;
import com.drizzlepal.domains.message.application.service.MessageAppService;
import com.drizzlepal.domains.message.infrastructure.controller.request.CommentCreateInfraRequest;

/**
 * {@link MessageInfraController} 参数校验分支测试，以及 {@link CommentCreateInfraRequest} 校验/转换测试。
 */
class MessageControllerBranchTest {

    private TokenContextProvider tokenContextProvider;
    private MessageInfraController controller;

    @BeforeEach
    void setUp() {
        MessageAppService messageService = mock(MessageAppService.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        controller = new MessageInfraController(messageService, tokenContextProvider);
    }

    @Test
    void listMessages_invalidPage_shouldThrow() {
        TestIo.input("page", 0);

        assertThrows(AccessDeniedException.class, () -> controller.listMessages(0, 10, null, null));

        TestIo.output("thrown", true);
    }

    @Test
    void listMessages_sizeTooSmall_shouldThrow() {
        TestIo.input("size", 0);

        assertThrows(AccessDeniedException.class, () -> controller.listMessages(1, 0, null, null));

        TestIo.output("thrown", true);
    }

    @Test
    void listMessages_sizeTooLarge_shouldThrow() {
        TestIo.input("size", 101);

        assertThrows(AccessDeniedException.class, () -> controller.listMessages(1, 101, null, null));

        TestIo.output("thrown", true);
    }

    @Test
    void markRead_blankMessageId_shouldThrow() {
        TestIo.input("messageId", " ");

        assertThrows(AccessDeniedException.class, () -> controller.markRead(" "));

        TestIo.output("thrown", true);
    }

    @Test
    void listComments_blankTargetType_shouldThrow() {
        TestIo.input("targetType", " ");

        assertThrows(AccessDeniedException.class, () -> controller.listComments(" ", "target-1", 1, 10));

        TestIo.output("thrown", true);
    }

    @Test
    void listComments_blankTargetId_shouldThrow() {
        TestIo.input("targetId", " ");

        assertThrows(AccessDeniedException.class, () -> controller.listComments("POST", " ", 1, 10));

        TestIo.output("thrown", true);
    }

    @Test
    void listComments_invalidPage_shouldThrow() {
        TestIo.input("page", 0);

        assertThrows(AccessDeniedException.class, () -> controller.listComments("POST", "target-1", 0, 10));

        TestIo.output("thrown", true);
    }

    @Test
    void listComments_sizeTooSmall_shouldThrow() {
        TestIo.input("size", 0);

        assertThrows(AccessDeniedException.class, () -> controller.listComments("POST", "target-1", 1, 0));

        TestIo.output("thrown", true);
    }

    @Test
    void listComments_sizeTooLarge_shouldThrow() {
        TestIo.input("size", 101);

        assertThrows(AccessDeniedException.class, () -> controller.listComments("POST", "target-1", 1, 101));

        TestIo.output("thrown", true);
    }

    @Test
    void createComment_nullRequest_shouldThrow() {
        TestIo.input("request", "null");

        assertThrows(AccessDeniedException.class, () -> controller.createComment(null));

        TestIo.output("thrown", true);
    }

    @Test
    void deleteComment_blankId_shouldThrow() {
        TestIo.input("commentId", " ");

        assertThrows(AccessDeniedException.class, () -> controller.deleteComment(" "));

        TestIo.output("thrown", true);
    }

    @Test
    void request_defaultConstructorAndAccessors_shouldRoundTrip() {
        CommentCreateInfraRequest request = new CommentCreateInfraRequest();
        request.setTargetType("POST");
        request.setTargetId("target-1");
        request.setParentId("parent-1");
        request.setContent("hello");

        TestIo.input("targetType", request.getTargetType());
        assertEquals("POST", request.getTargetType());
        assertEquals("target-1", request.getTargetId());
        assertEquals("parent-1", request.getParentId());
        assertEquals("hello", request.getContent());
        TestIo.output("content", request.getContent());
    }

    @Test
    void request_validateBlankTargetType_shouldThrow() {
        CommentCreateInfraRequest request = new CommentCreateInfraRequest(null, "target-1", null, "hello");

        TestIo.input("targetType", "null");

        assertThrows(AccessDeniedException.class, request::validate);

        TestIo.output("thrown", true);
    }

    @Test
    void request_validateBlankTargetId_shouldThrow() {
        CommentCreateInfraRequest request = new CommentCreateInfraRequest("POST", " ", null, "hello");

        TestIo.input("targetId", " ");

        assertThrows(AccessDeniedException.class, request::validate);

        TestIo.output("thrown", true);
    }

    @Test
    void request_validateBlankContent_shouldThrow() {
        CommentCreateInfraRequest request = new CommentCreateInfraRequest("POST", "target-1", null, "");

        TestIo.input("content", "");

        assertThrows(AccessDeniedException.class, request::validate);

        TestIo.output("thrown", true);
    }

    @Test
    void request_toCommand_shouldMapFields() {
        CommentCreateInfraRequest request = new CommentCreateInfraRequest("POST", "target-1", "parent-1", "hello");

        TestIo.input("request", "valid");
        CommentCreateAppDto command = request.toCommand();

        TestIo.output("targetType", command.getTargetType());
        assertEquals("POST", command.getTargetType());
        assertEquals("target-1", command.getTargetId());
        assertEquals("parent-1", command.getParentId());
        assertEquals("hello", command.getContent());
    }
}
