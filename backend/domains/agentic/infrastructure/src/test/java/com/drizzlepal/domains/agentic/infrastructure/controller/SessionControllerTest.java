package com.drizzlepal.domains.agentic.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.application.dto.MessageAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionDetailAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionPageAppDto;
import com.drizzlepal.domains.agentic.application.service.ProviderAppService;
import com.drizzlepal.domains.agentic.application.service.SessionAppService;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SessionInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class SessionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SessionAppService sessionAdminService;

    /** 同扫描包内的 ProviderAdminInfraController 也会被注册，需一并 mock 其依赖。 */
    @MockitoBean
    private ProviderAppService providerAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void create_shouldReturnSession() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(sessionAdminService.create(any(), eq("user-1")))
                .thenReturn(new SessionAppDto("s1", "新会话", "provider-1", "gpt-4", "user-1", "ACTIVE", 0, "user-1",
                        LocalDateTime.of(2026, 8, 12, 10, 0), "user-1", LocalDateTime.of(2026, 8, 12, 10, 0), null,
                        null, List.of()));
        String body = objectMapper.writeValueAsString(java.util.Map.of("title", "新会话", "providerId", "provider-1",
                "model", "gpt-4"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("id", "s1");
        mockMvc.perform(post("/api/agentic/sessions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("s1"))
                .andExpect(jsonPath("$.title").value("新会话")).andExpect(jsonPath("$.userId").value("user-1"));
    }

    @Test
    void page_shouldReturnPagedSessions() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(sessionAdminService.pageByUserId(eq("user-1"), anyInt(), anyInt(), any()))
                .thenReturn(new SessionPageAppDto(
                        List.of(new SessionAppDto("s1", "会话一", "provider-1", "gpt-4", "user-1", "ACTIVE", 2, "user-1",
                                LocalDateTime.of(2026, 8, 12, 10, 0), "user-1", LocalDateTime.of(2026, 8, 12, 10, 0),
                                null, null, List.of())),
                        1, 1, 20));

        TestIo.input("page", 1);
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/agentic/sessions")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id").value("s1"));
    }

    @Test
    void findById_shouldReturnSessionDetail() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        SessionDetailAppDto detail = new SessionDetailAppDto();
        detail.setId("s1");
        detail.setTitle("会话详情");
        detail.setProviderId("provider-1");
        detail.setModel("gpt-4");
        detail.setUserId("user-1");
        detail.setCreatedBy("user-1");
        detail.setStatus("ACTIVE");
        detail.setMessageCount(1);
        detail.setMessages(List.of(new MessageAppDto("m1", "s1", "user", "你好", 10, null, "user-1",
                LocalDateTime.of(2026, 8, 12, 10, 1))));
        when(sessionAdminService.findById("s1", "user-1")).thenReturn(detail);

        TestIo.input("id", "s1");
        TestIo.output("status", 200);
        TestIo.output("messageCount", 1);
        mockMvc.perform(get("/api/agentic/sessions/s1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("s1")).andExpect(jsonPath("$.title").value("会话详情"))
                .andExpect(jsonPath("$.messages[0].id").value("m1"));
    }

}
