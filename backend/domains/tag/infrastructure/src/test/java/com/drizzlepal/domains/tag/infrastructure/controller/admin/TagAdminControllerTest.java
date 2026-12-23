package com.drizzlepal.domains.tag.infrastructure.controller.admin;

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
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.service.TagAppService;
import com.drizzlepal.domains.tag.application.service.TagCategoryAppService;
import com.drizzlepal.domains.tag.infrastructure.controller.TagAdminInfraController;
import com.drizzlepal.domains.tag.infrastructure.controller.TestWebMvcApplication;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TagAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class TagAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 12, 10, 0);

    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 12, 11, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TagAppService tagAdminService;

    @MockitoBean
    private TagCategoryAppService tagCategoryAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void create_shouldReturn200() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(tagAdminService.create(any(), any())).thenReturn(new TagAppDto("t1", "Java", null, List.of("c1"),
                "#fff000", "desc", null, 0, "admin", "admin", CREATED_AT, UPDATED_AT, false));
        String body = objectMapper.writeValueAsString(java.util.Map.of("name", "Java", "categoryIds", List.of("c1"), "color", "#ff0000"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/admin/tags").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("t1"))
                .andExpect(jsonPath("$.name").value("Java")).andExpect(jsonPath("$.createdBy").value("admin"))
                .andExpect(jsonPath("$.createdAt").value("2026-08-12T10:00:00"));
    }

    @Test
    void page_shouldReturnPagedResult() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(tagAdminService.page(any(), any(), any(), any()))
                .thenReturn(new PageResult<>(List.of(new TagAppDto("t1", "Java", null, List.of("c1"), "#fff000", "desc",
                        null, 0, "admin", "admin", CREATED_AT, UPDATED_AT, false)), 1, 1, 20));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/tags")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("t1"));
    }

    @Test
    void recalcUsage_shouldReturnCorrectedCount() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(tagAdminService.recalcUsageCounts("user-1")).thenReturn(7);

        TestIo.input("operatorId", "user-1");
        TestIo.output("corrected", 7);
        mockMvc.perform(post("/api/admin/tags/recalc-usage")).andExpect(status().isOk())
                .andExpect(jsonPath("$.corrected").value(7));
    }

}
