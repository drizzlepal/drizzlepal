package com.drizzlepal.domains.agentic.infrastructure.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.agentic.application.dto.MessageAppDto;
import com.drizzlepal.domains.agentic.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionDetailAppDto;
import com.drizzlepal.domains.agentic.application.service.SessionAppService;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.CreateSessionInfraRequest;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.SendMessageInfraRequest;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.UpdateSessionInfraRequest;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.commons.test.TestIo;

/** 会话管理控制器纯 Java 单测（不依赖 Spring 上下文，直接实例化并调用方法）。 */
class SessionInfraControllerTest {

    private SessionAppService sessionAdminService = mock(SessionAppService.class);
    private TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
    private SessionInfraController controller =
            new SessionInfraController(sessionAdminService, tokenContextProvider);

    private SessionAppDto sessionDto() {
        return new SessionAppDto("session-1", "标题", "provider-1", "gpt-4", "user-1", "ACTIVE", 0,
                "admin", LocalDateTime.now(), "admin", LocalDateTime.now(), null, null, List.of());
    }

    private SessionDetailAppDto sessionDetailDto() {
        SessionDetailAppDto dto = new SessionDetailAppDto();
        dto.setId("session-1");
        dto.setTitle("标题");
        dto.setProviderId("provider-1");
        dto.setModel("gpt-4");
        dto.setUserId("user-1");
        dto.setStatus("ACTIVE");
        dto.setMessageCount(0);
        dto.setCreatedBy("admin");
        dto.setUpdatedBy("admin");
        dto.setCreatedAt("2026-08-12T10:00:00");
        dto.setUpdatedAt("2026-08-12T11:00:00");
        dto.setMessages(List.of());
        return dto;
    }

    @Test
    void create_shouldReturnOk() {
        CreateSessionInfraRequest request = new CreateSessionInfraRequest();
        request.setTitle("标题");
        request.setProviderId("provider-1");
        request.setModel("gpt-4");
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(sessionAdminService.create(any(), anyString())).thenReturn(sessionDto());

        TestIo.input("action", "create");
        var result = controller.create(request);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void findById_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(sessionAdminService.findById(anyString(), anyString())).thenReturn(sessionDetailDto());

        TestIo.input("action", "findById");
        var result = controller.findById("session-1");
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void page_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(sessionAdminService.pageByUserId(anyString(), anyInt(), anyInt(), anyString()))
                .thenReturn(new com.drizzlepal.domains.agentic.application.dto.SessionPageAppDto(
                        List.of(sessionDto()), 1L, 1, 20));

        TestIo.input("action", "page");
        var result = controller.page(1, 20, null);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void update_shouldReturnOk() {
        UpdateSessionInfraRequest request = new UpdateSessionInfraRequest();
        request.setTitle("新标题");
        request.setModel("gpt-3.5");
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(sessionAdminService.update(any(), anyString())).thenReturn(sessionDto());

        TestIo.input("action", "update");
        var result = controller.update("session-1", request);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void archive_shouldReturnNoContent() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        TestIo.input("action", "archive");
        var result = controller.archive("session-1");
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(204, result.getStatusCode().value());
    }

    @Test
    void restore_shouldReturnNoContent() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        TestIo.input("action", "restore");
        var result = controller.restore("session-1");
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(204, result.getStatusCode().value());
    }

    @Test
    void delete_shouldReturnNoContent() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        TestIo.input("action", "delete");
        var result = controller.delete("session-1");
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(204, result.getStatusCode().value());
    }

    @Test
    void sendMessage_shouldReturnOk() {
        SendMessageInfraRequest request = new SendMessageInfraRequest();
        request.setProviderId("provider-1");
        request.setModel("gpt-4");
        request.setContent("你好");
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(sessionAdminService.sendMessage(any(), anyString())).thenReturn(
                new MessageAppDto("msg-1", "session-1", "user", "你好", 10, null, "admin", LocalDateTime.now()));

        TestIo.input("action", "sendMessage");
        var result = controller.sendMessage("session-1", request);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void getMessages_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(sessionAdminService.getMessages(anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new MessagePageAppDto(List.of(), 0L, 1, 50));

        TestIo.input("action", "getMessages");
        var result = controller.getMessages("session-1", 1, 50);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void create_withoutToken_shouldThrow() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());
        CreateSessionInfraRequest request = new CreateSessionInfraRequest();

        TestIo.input("action", "create_noToken");
        org.junit.jupiter.api.Assertions.assertThrows(
                com.drizzlepal.domains.common.application.exception.AccessDeniedException.class,
                () -> controller.create(request));
    }
}
