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
import com.drizzlepal.domains.tool.application.dto.ToolAppDto;
import com.drizzlepal.domains.tool.application.service.ToolAdminAppService;
import com.drizzlepal.domains.tool.application.service.ToolAppService;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNodeDomainValueObj;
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

@WebMvcTest(controllers = ToolInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class ToolControllerTest {

    private static final TagInfoDomainValueObj TAG = new TagInfoDomainValueObj("tag-1", "计算", List.of("cat-1"),
            "#ff0000", "计算类标签");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ToolAppService toolService;

    /** 同扫描包内的 ToolAdminInfraController 也会被注册，需一并 mock 其依赖。 */
    @MockitoBean
    private ToolAdminAppService toolAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    private ToolAppDto toolResult(String id, String code, String name) {
        return new ToolAppDto(id, code, name, "描述", "MATH", "calculator.svg", true, 1, false, List.of(TAG));
    }

    @Test
    void page_shouldReturnPagedTools() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(toolService.page(any(Pageable.class), isNull(), isNull(), isNull(), eq("user-1")))
                .thenReturn(new PageResult<>(List.of(toolResult("tool-1", "bmi", "BMI 计算器")), 1, 1, 24));

        TestIo.input("page", 1);
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/tools")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("tool-1"))
                .andExpect(jsonPath("$.records[0].tags[0].categoryIds[0]").value("cat-1"));
    }

    @Test
    void execute_shouldReturnToolResult() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(toolService.execute(eq("bmi"), any(), eq("user-1"))).thenReturn(java.util.Map.of("bmi", 22.9));
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("code", "bmi", "params", java.util.Map.of("weight", 70, "height", 175)));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("code", "bmi");
        mockMvc.perform(post("/api/tools/execute").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("bmi"))
                .andExpect(jsonPath("$.result.bmi").value(22.9));
    }

    @Test
    void getTagTree_shouldReturnTagCategoryTree() throws Exception {
        when(toolService.getTagTree()).thenReturn(
                List.of(new TagCategoryNodeDomainValueObj("cat-1", "计算", null, 1, "计算类", List.of(), List.of(TAG))));

        TestIo.input("operatorId", "user-1");
        TestIo.output("status", 200);
        TestIo.output("categoryName", "计算");
        mockMvc.perform(get("/api/tools/tags/tree")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("cat-1")).andExpect(jsonPath("$[0].name").value("计算"))
                .andExpect(jsonPath("$[0].tags[0].name").value("计算"));
    }

}
