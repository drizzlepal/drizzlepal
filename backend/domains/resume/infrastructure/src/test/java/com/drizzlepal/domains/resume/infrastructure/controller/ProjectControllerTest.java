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
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.service.ProjectAppService;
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

/** 项目经历控制器单测：列表、创建与删除路由与字段映射。 */
@WebMvcTest(controllers = ProjectInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class ProjectControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 1, 10, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProjectAppService projectService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void list_shouldReturnOwnedProjects() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(projectService.list("user-1"))
                .thenReturn(List.of(new ProjectAppDto("project-1", "交易中台", "某公司", "后端", "2023-01", "2024-06",
                        "Spring", "性能提升30%", "核心重构", CREATED_AT)));

        TestIo.input("path", "/api/resumes/projects");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/resumes/projects")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("project-1")).andExpect(jsonPath("$[0].name").value("交易中台"))
                .andExpect(jsonPath("$[0].role").value("后端")).andExpect(jsonPath("$[0].techStack").value("Spring"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-01-01T10:00:00"));
    }

    @Test
    void create_shouldReturnCreatedProject() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(projectService.create(any(), eq("user-1")))
                .thenReturn(new ProjectAppDto("project-1", "交易中台", "某公司", "后端", "2023-01", "2024-06", "Spring",
                        "性能提升30%", "核心重构", CREATED_AT));
        String body = objectMapper.writeValueAsString(java.util.Map.of("name", "交易中台", "organization", "某公司", "role",
                "后端", "startDate", "2023-01", "endDate", "2024-06", "techStack", "Spring", "highlights", "性能提升30%",
                "description", "核心重构"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/resumes/projects").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("project-1"))
                .andExpect(jsonPath("$.name").value("交易中台")).andExpect(jsonPath("$.organization").value("某公司"))
                .andExpect(jsonPath("$.startDate").value("2023-01"));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        TestIo.input("projectId", "project-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/resumes/projects/project-1")).andExpect(status().isNoContent());
        verify(projectService).delete("project-1", "user-1");
    }

}
