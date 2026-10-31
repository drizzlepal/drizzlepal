package com.drizzlepal.domains.agentic.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.application.dto.ProviderAppDto;
import com.drizzlepal.domains.agentic.application.service.ProviderAppService;
import com.drizzlepal.domains.agentic.application.service.SessionAppService;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProviderAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class ProviderAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProviderAppService providerAdminService;

    /** 同扫描包内的 SessionInfraController 也会被注册，需一并 mock 其依赖。 */
    @MockitoBean
    private SessionAppService sessionAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void create_shouldReturnProvider() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(providerAdminService.create(any(), eq("user-1")))
                .thenReturn(new ProviderAppDto(UUID.fromString("11111111-1111-1111-1111-111111111111"), "OpenAI",
                        "https://api.openai.com", "gpt-4", true, "user-1", LocalDateTime.of(2026, 8, 12, 10, 0),
                        "user-1", LocalDateTime.of(2026, 8, 12, 10, 0)));
        String body = objectMapper.writeValueAsString(java.util.Map.of("name", "OpenAI", "baseUrl",
                "https://api.openai.com", "apiKey", "sk-test", "defaultModel", "gpt-4"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("name", "OpenAI");
        mockMvc.perform(post("/api/agentic/providers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("11111111-1111-1111-1111-111111111111"))
                .andExpect(jsonPath("$.name").value("OpenAI")).andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void page_shouldReturnPagedProviders() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(providerAdminService.findAll("user-1")).thenReturn(
                List.of(new ProviderAppDto(UUID.fromString("11111111-1111-1111-1111-111111111111"), "OpenAI",
                        "https://api.openai.com", "gpt-4", true, "user-1", LocalDateTime.of(2026, 8, 12, 10, 0),
                        "user-1", LocalDateTime.of(2026, 8, 12, 10, 0)),
                        new ProviderAppDto(UUID.fromString("22222222-2222-2222-2222-222222222222"), "Anthropic",
                                "https://api.anthropic.com", "claude-4", true, "user-1",
                                LocalDateTime.of(2026, 8, 12, 10, 0), "user-1",
                                LocalDateTime.of(2026, 8, 12, 10, 0))));

        TestIo.input("page", 1);
        TestIo.output("status", 200);
        TestIo.output("total", 2);
        mockMvc.perform(get("/api/agentic/providers")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.records[0].name").value("OpenAI"))
                .andExpect(jsonPath("$.records[1].name").value("Anthropic"));
    }

    @Test
    void findAll_shouldReturnAllProviders() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(providerAdminService.findAll("user-1"))
                .thenReturn(List.of(new ProviderAppDto(UUID.fromString("33333333-3333-3333-3333-333333333333"),
                        "Azure", "https://azure.openai.com", "gpt-4", true, "user-1",
                        LocalDateTime.of(2026, 8, 12, 10, 0), "user-1", LocalDateTime.of(2026, 8, 12, 10, 0))));

        TestIo.input("operatorId", "user-1");
        TestIo.output("status", 200);
        TestIo.output("providerCount", 1);
        mockMvc.perform(get("/api/agentic/providers/all")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("33333333-3333-3333-3333-333333333333"))
                .andExpect(jsonPath("$[0].name").value("Azure")).andExpect(jsonPath("$.length()").value(1));
    }

}
