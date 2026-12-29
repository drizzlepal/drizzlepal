package com.drizzlepal.domains.agentic.infrastructure.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.agentic.application.dto.CreateProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.ProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.UpdateProviderAppDto;
import com.drizzlepal.domains.agentic.application.service.ProviderAppService;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.ProviderCreateInfraRequest;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.ProviderUpdateInfraRequest;
import com.drizzlepal.domains.agentic.infrastructure.controller.response.ProviderPageInfraResult;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

/** 提供商管理控制器纯 Java 单测（不依赖 Spring 上下文，直接实例化并调用方法）。 */
class ProviderAdminInfraControllerTest {

    private ProviderAppService providerAdminService = mock(ProviderAppService.class);
    private TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
    private ProviderAdminInfraController controller =
            new ProviderAdminInfraController(providerAdminService, tokenContextProvider);

    private ProviderAppDto dto() {
        return new ProviderAppDto(UUID.randomUUID(), "提供商名", "http://base", "gpt-4", true,
                "admin", LocalDateTime.now(), "admin", LocalDateTime.now());
    }

    @Test
    void create_shouldReturnOk() {
        ProviderCreateInfraRequest request = new ProviderCreateInfraRequest();
        request.setName("提供商名");
        request.setBaseUrl("http://base");
        request.setApiKey("key");
        request.setDefaultModel("gpt-4");
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(providerAdminService.create(any(CreateProviderAppDto.class), anyString())).thenReturn(dto());

        TestIo.input("action", "create");
        var result = controller.create(request);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void update_shouldReturnOk() {
        ProviderUpdateInfraRequest request = new ProviderUpdateInfraRequest();
        request.setName("新名称");
        request.setBaseUrl("http://new");
        request.setApiKey("newkey");
        request.setDefaultModel("gpt-3.5");
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(providerAdminService.update(any(UpdateProviderAppDto.class), anyString())).thenReturn(dto());

        TestIo.input("action", "update");
        var result = controller.update("provider-1", request);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void findById_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(providerAdminService.findById(anyString(), anyString())).thenReturn(dto());

        TestIo.input("action", "findById");
        var result = controller.findById("provider-1");
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void findAll_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(providerAdminService.findAll(anyString())).thenReturn(List.of(dto()));

        TestIo.input("action", "findAll");
        var result = controller.findAll();
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void page_shouldReturnOk() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(providerAdminService.page(any(Pageable.class), anyString(), anyString()))
                .thenReturn(new PageResult<>(List.of(dto()), 1L, 1, 10));

        TestIo.input("action", "page");
        var result = controller.page(1, 10, null);
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void deleteById_shouldReturnNoContent() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        TestIo.input("action", "deleteById");
        var result = controller.deleteById("provider-1");
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(204, result.getStatusCode().value());
    }

    @Test
    void create_withoutToken_shouldThrow() {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());
        ProviderCreateInfraRequest request = new ProviderCreateInfraRequest();

        TestIo.input("action", "create_noToken");
        org.junit.jupiter.api.Assertions.assertThrows(
                com.drizzlepal.domains.common.application.exception.AccessDeniedException.class,
                () -> controller.create(request));
    }
}
