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
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.service.KnowledgeAppService;
import com.drizzlepal.domains.resume.application.service.SkillAppService;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 技能控制器单测：列表（关键字/类别过滤）、创建与技能关联知识查询。 */
@WebMvcTest(controllers = SkillInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class SkillControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 1, 10, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SkillAppService skillService;

    @MockitoBean
    private KnowledgeAppService knowledgeService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void list_shouldFilterByKeywordAndCategory() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(skillService.list("Java", "后端", "user-1")).thenReturn(
                List.of(new SkillAppDto("skill-1", "Java", "后端", 4, 3, "多年经验", List.of("kn-1"), CREATED_AT)));

        TestIo.input("params", "keyword=Java&category=后端");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/resumes/skills").param("keyword", "Java").param("category", "后端"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value("skill-1"))
                .andExpect(jsonPath("$[0].proficiency").value(4)).andExpect(jsonPath("$[0].years").value(3))
                .andExpect(jsonPath("$[0].knowledgeIds[0]").value("kn-1"));
    }

    @Test
    void list_shouldFallbackToDefaultUserFilter() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(skillService.list(null, null, "user-1")).thenReturn(List.of());

        TestIo.input("params", "<无过滤参数>");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/resumes/skills")).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void create_shouldReturnCreatedSkill() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(skillService.create(any(), eq("user-1")))
                .thenReturn(new SkillAppDto("skill-1", "Java", "后端", 4, 3, "多年经验", List.of(), CREATED_AT));
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("name", "Java", "category", "后端", "proficiency", 4, "years", 3, "description", "多年经验"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/resumes/skills").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("skill-1"))
                .andExpect(jsonPath("$.category").value("后端"))
                .andExpect(jsonPath("$.createdAt").value("2026-01-01T10:00:00"));
    }

    @Test
    void listKnowledge_shouldReturnSkillKnowledge() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(skillService.findById("skill-1", "user-1"))
                .thenReturn(new SkillAppDto("skill-1", "Java", "后端", 4, 3, "多年经验", List.of("kn-1"), CREATED_AT));
        when(knowledgeService.list(null, "skill-1", "user-1")).thenReturn(
                List.of(new KnowledgeAppDto("kn-1", "Spring 事务", "事务摘要", "事务正文", "markdown", List.of("skill-1"),
                        CREATED_AT)));

        TestIo.input("path", "/api/resumes/skills/skill-1/knowledge");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/resumes/skills/skill-1/knowledge")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("kn-1")).andExpect(jsonPath("$[0].title").value("Spring 事务"))
                .andExpect(jsonPath("$[0].skillIds[0]").value("skill-1"));
    }

}
