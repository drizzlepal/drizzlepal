package com.drizzlepal.domains.tag.infrastructure.controller.admin;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.dto.TagCategoryResult;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTreeNode;
import com.drizzlepal.domains.tag.application.service.TagAdminService;
import com.drizzlepal.domains.tag.application.service.TagCategoryAdminService;
import com.drizzlepal.domains.tag.infrastructure.controller.TagCategoryAdminController;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TagCategoryAdminController.class)
class TagCategoryAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 12, 10, 0);

    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 12, 11, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TagCategoryAdminService tagCategoryAdminService;

    @MockitoBean
    private TagAdminService tagAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void create_shouldReturn200() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(tagCategoryAdminService.create(any(), any())).thenReturn(new TagCategoryResult("c1", "Backend", null, 1,
                "desc", "admin", "admin", CREATED_AT, UPDATED_AT, false));
        String body = objectMapper.writeValueAsString(java.util.Map.of("name", "Backend", "sort", 1));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/admin/tag-categories").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("c1"))
                .andExpect(jsonPath("$.name").value("Backend")).andExpect(jsonPath("$.updatedBy").value("admin"));
    }

    @Test
    void findTree_shouldReturnTree() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(tagCategoryAdminService.findTree(any())).thenReturn(List.of(new TagCategoryTreeNode("c1", "Backend", null,
                1, "desc", "admin", "admin", CREATED_AT, UPDATED_AT, false, List.of(new TagCategoryTreeNode("c2",
                        "Java", "c1", 2, "child", "admin", "admin", CREATED_AT, UPDATED_AT, false, List.of())))));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/tag-categories/tree")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("c1")).andExpect(jsonPath("$[0].children[0].id").value("c2"));
    }

}
