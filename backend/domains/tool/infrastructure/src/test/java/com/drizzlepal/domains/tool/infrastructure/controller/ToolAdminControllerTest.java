package com.drizzlepal.domains.tool.infrastructure.controller;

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
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tool.application.dto.CreateToolAppDto;
import com.drizzlepal.domains.tool.application.dto.ToolAppDto;
import com.drizzlepal.domains.tool.application.service.ToolAdminAppService;
import com.drizzlepal.domains.tool.application.service.ToolAppService;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfoDomainValueObj;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ToolAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class ToolAdminControllerTest {

    private static final TagInfoDomainValueObj TAG = new TagInfoDomainValueObj("tag-1", "计算", List.of("cat-1"),
            "#ff0000", "计算类标签");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ToolAdminAppService toolAdminService;

    /** 同扫描包内的 ToolInfraController 也会被注册，需一并 mock 其依赖。 */
    @MockitoBean
    private ToolAppService toolService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    private ToolAppDto toolResult(String id, String code, String name) {
        return new ToolAppDto(id, code, name, "描述", "MATH", "calculator.svg", true, 1, false, List.of(TAG));
    }

    @Test
    void create_shouldReturnTool() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(toolAdminService.create(any(CreateToolAppDto.class), eq("user-1")))
                .thenReturn(toolResult("tool-1", "bmi", "BMI 计算器"));
        String body = objectMapper.writeValueAsString(java.util.Map.of("code", "bmi", "name", "BMI 计算器", "category",
                "MATH", "enabled", true, "sortOrder", 1, "tagIds", List.of("tag-1")));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("id", "tool-1");
        mockMvc.perform(post("/api/admin/tools").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("tool-1"))
                .andExpect(jsonPath("$.code").value("bmi")).andExpect(jsonPath("$.name").value("BMI 计算器"));
    }

    @Test
    void page_shouldReturnPagedTools() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(toolAdminService.page(any(Pageable.class), isNull(), isNull(), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(toolResult("tool-1", "bmi", "BMI 计算器")), 1, 1, 20));

        TestIo.input("page", 1);
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/admin/tools")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("tool-1"))
                .andExpect(jsonPath("$.records[0].builtIn").value(false));
    }

    @Test
    void findById_shouldReturnToolDetail() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(toolAdminService.findById("tool-1", "user-1")).thenReturn(toolResult("tool-1", "bmi", "BMI 计算器"));

        TestIo.input("id", "tool-1");
        TestIo.output("status", 200);
        TestIo.output("tagCount", 1);
        mockMvc.perform(get("/api/admin/tools/tool-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("tool-1")).andExpect(jsonPath("$.category").value("MATH"))
                .andExpect(jsonPath("$.tags[0].name").value("计算"));
    }

}
