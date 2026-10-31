package com.drizzlepal.domains.resume.infrastructure.controller;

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
import com.drizzlepal.domains.resume.application.dto.KnowledgeAppDto;
import com.drizzlepal.domains.resume.application.service.KnowledgeAppService;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 知识条目控制器单测：列表（关键字/技能过滤）、创建与删除路由与字段映射。 */
@WebMvcTest(controllers = KnowledgeInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class KnowledgeControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 1, 10, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private KnowledgeAppService knowledgeService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void list_shouldFilterByKeywordAndSkillId() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(knowledgeService.list("事务", "skill-1", "user-1")).thenReturn(
                List.of(new KnowledgeAppDto("kn-1", "Spring 事务", "事务摘要", "事务正文", "markdown", List.of("skill-1"),
                        CREATED_AT)));

        TestIo.input("path", "/api/resumes/knowledge");
        TestIo.output("result", "kn-1 Spring 事务");
        mockMvc.perform(get("/api/resumes/knowledge").param("keyword", "事务").param("skillId", "skill-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value("kn-1"))
                .andExpect(jsonPath("$[0].title").value("Spring 事务"))
                .andExpect(jsonPath("$[0].bodyFormat").value("markdown"));
    }

    @Test
    void create_shouldReturnCreatedKnowledge() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(knowledgeService.create(any(), eq("user-1")))
                .thenReturn(new KnowledgeAppDto("kn-1", "Spring 事务", "事务摘要", "事务正文", "markdown", List.of("skill-1"),
                        CREATED_AT));
        String body = objectMapper.writeValueAsString(java.util.Map.of("title", "Spring 事务", "summary", "事务摘要",
                "body", "事务正文", "bodyFormat", "markdown", "skillIds", List.of("skill-1")));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/resumes/knowledge").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("kn-1"))
                .andExpect(jsonPath("$.title").value("Spring 事务"))
                .andExpect(jsonPath("$.createdAt").value("2026-01-01T10:00:00"));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        TestIo.input("knowledgeId", "kn-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/resumes/knowledge/kn-1")).andExpect(status().isNoContent());
        verify(knowledgeService).delete("kn-1", "user-1");
    }

}
