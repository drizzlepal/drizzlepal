package com.drizzlepal.domains.resume.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.application.dto.CreateResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.ResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.resume.application.service.KnowledgeAppService;
import com.drizzlepal.domains.resume.application.service.ResumeAppService;
import com.drizzlepal.domains.resume.application.service.SkillAppService;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 简历控制器单测：路由、状态码、字段映射与字面量子路径优先级。 */
class ResumeControllerTest {

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private ResumeAppService resumeService;

    private SkillAppService skillService;

    private KnowledgeAppService knowledgeService;

    private TokenContextProvider tokenContextProvider;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        resumeService = mock(ResumeAppService.class);
        skillService = mock(SkillAppService.class);
        knowledgeService = mock(KnowledgeAppService.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ResumeInfraController(resumeService, tokenContextProvider),
                        new SkillInfraController(skillService, knowledgeService, tokenContextProvider))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper)).build();
    }

    @Test
    void page_shouldReturnPagedResumeList() throws Exception {
        when(resumeService.page(any(), anyString()))
                .thenReturn(new PageResult<>(List.of(resumeResult("resume-1", "后端简历", ResumeStatusDomainEnum.DRAFT)), 1, 1, 20));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/resumes").param("page", "1").param("size", "20")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id").value("resume-1"))
                .andExpect(jsonPath("$.records[0].status").value("DRAFT"));
    }

    @Test
    void create_shouldReturnCreatedResume() throws Exception {
        when(resumeService.create(any(CreateResumeAppDto.class), anyString()))
                .thenReturn(resumeResult("resume-1", "后端简历", ResumeStatusDomainEnum.DRAFT));
        String body = objectMapper
                .writeValueAsString(java.util.Map.of("name", "后端简历", "targetPosition", "Java 工程师", "profile", "{}"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/resumes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("resume-1"))
                .andExpect(jsonPath("$.name").value("后端简历")).andExpect(jsonPath("$.skills").isArray());
    }

    @Test
    void findById_shouldReturnAssembledResume() throws Exception {
        ResumeAppDto result = new ResumeAppDto("resume-1", "后端简历", "Java 工程师", "COMPLETED", "tpl-classic", "经典简历", "{}",
                List.of(new SkillAppDto("skill-1", "Java", "后端", 4, 3, "多年经验", List.of("kn-1"),
                        LocalDateTime.of(2026, 1, 1, 10, 0))),
                List.of(new ProjectAppDto("project-1", "交易中台", "某公司", "后端", "2023-01", "2024-06", "Spring", "性能提升30%",
                        "核心重构", LocalDateTime.of(2026, 1, 1, 10, 0))),
                LocalDateTime.of(2026, 1, 1, 10, 0));
        when(resumeService.findById("resume-1", "user-1")).thenReturn(result);

        TestIo.input("resumeId", "resume-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/resumes/resume-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.templateName").value("经典简历"))
                .andExpect(jsonPath("$.skills[0].knowledgeIds[0]").value("kn-1"))
                .andExpect(jsonPath("$.projects[0].name").value("交易中台"));
    }

    @Test
    void replaceSkills_shouldReturn204() throws Exception {
        String body = objectMapper.writeValueAsString(java.util.Map.of("skillIds", List.of("skill-1")));

        TestIo.input("body", body);
        TestIo.output("status", 204);
        mockMvc.perform(put("/api/resumes/resume-1/skills").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNoContent());
        verify(resumeService).replaceSkills(eq("resume-1"), eq(List.of("skill-1")), eq("user-1"));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        TestIo.input("resumeId", "resume-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/resumes/resume-1")).andExpect(status().isNoContent());
        verify(resumeService).delete("resume-1", "user-1");
    }

    @Test
    void skillList_shouldPreferLiteralPathOverResumeIdVariable() throws Exception {
        when(skillService.list(any(), any(), anyString())).thenReturn(
                List.of(new SkillAppDto("skill-1", "Java", "后端", 4, 3, "多年经验", List.of(), LocalDateTime.now())));

        TestIo.input("path", "/api/resumes/skills");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/resumes/skills")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("skill-1"));
    }

    @Test
    void findById_withoutCurrentUser_shouldThrowCurrentUserNotFoundException() {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());

        TestIo.output("exception", CurrentUserNotFoundAppException.class.getSimpleName());
        Throwable thrown = assertThrows(Throwable.class, () -> mockMvc.perform(get("/api/resumes/resume-1")));
        Throwable cause = thrown.getCause() == null ? thrown : thrown.getCause();
        assertInstanceOf(CurrentUserNotFoundAppException.class, cause);
    }

    private ResumeAppDto resumeResult(String id, String name, ResumeStatusDomainEnum status) {
        return new ResumeAppDto(id, name, "Java 工程师", status.name(), null, null, "{}", List.of(), List.of(),
                LocalDateTime.of(2026, 1, 1, 10, 0));
    }

}
