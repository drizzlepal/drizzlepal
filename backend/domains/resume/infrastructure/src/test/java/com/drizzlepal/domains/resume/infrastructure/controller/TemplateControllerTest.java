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
import com.drizzlepal.domains.resume.application.dto.TemplateAppDto;
import com.drizzlepal.domains.resume.application.service.TemplateAppService;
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

/** 简历模板控制器单测：列表（内置模板只读）、创建与删除路由与字段映射。 */
@WebMvcTest(controllers = TemplateInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class TemplateControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 1, 10, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TemplateAppService templateService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void list_shouldReturnTemplatesIncludingBuiltin() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(templateService.list("user-1")).thenReturn(
                List.of(new TemplateAppDto("tpl-classic", "经典简历", "内置经典模板", "{\"columns\":1}", true, CREATED_AT),
                        new TemplateAppDto("tpl-custom", "我的模板", "自定义描述", "{\"columns\":2}", false, CREATED_AT)));

        TestIo.input("path", "/api/resumes/templates");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/resumes/templates")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("tpl-classic")).andExpect(jsonPath("$[0].builtin").value(true))
                .andExpect(jsonPath("$[0].layout").value("{\"columns\":1}"))
                .andExpect(jsonPath("$[1].id").value("tpl-custom")).andExpect(jsonPath("$[1].builtin").value(false))
                .andExpect(jsonPath("$[1].name").value("我的模板"));
    }

    @Test
    void create_shouldReturnCreatedTemplate() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(templateService.create(any(), eq("user-1")))
                .thenReturn(new TemplateAppDto("tpl-custom", "我的模板", "自定义描述", "{\"columns\":2}", false, CREATED_AT));
        String body = objectMapper
                .writeValueAsString(java.util.Map.of("name", "我的模板", "description", "自定义描述", "layout", "{\"columns\":2}"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/resumes/templates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("tpl-custom"))
                .andExpect(jsonPath("$.name").value("我的模板")).andExpect(jsonPath("$.builtin").value(false))
                .andExpect(jsonPath("$.createdAt").value("2026-01-01T10:00:00"));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        TestIo.input("templateId", "tpl-custom");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/resumes/templates/tpl-custom")).andExpect(status().isNoContent());
        verify(templateService).delete("tpl-custom", "user-1");
    }

}
