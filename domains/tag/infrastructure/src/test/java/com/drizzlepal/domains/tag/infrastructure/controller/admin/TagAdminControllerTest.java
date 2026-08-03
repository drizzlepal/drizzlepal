package com.drizzlepal.domains.tag.infrastructure.controller.admin;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.admin.TagAdminService;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;
import com.drizzlepal.domains.tag.application.model.DomainApplicationPage;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TagAdminController.class)
class TagAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TagAdminService tagAdminService;

    @MockitoBean
    private TagCategoryAdminService tagCategoryAdminService;

    @Test
    void create_shouldReturn200() throws Exception {
        when(tagAdminService.create(any())).thenReturn(new TagResult("t1", "Java", "c1", "#fff000", "desc"));
        String body = objectMapper.writeValueAsString(java.util.Map.of("name", "Java", "categoryId", "c1"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/admin/tags").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("t1"))
                .andExpect(jsonPath("$.name").value("Java"));
    }

    @Test
    void page_shouldReturnPagedResult() throws Exception {
        when(tagAdminService.page(any(), any(), any())).thenReturn(
                new DomainApplicationPage<>(List.of(new TagResult("t1", "Java", "c1", "#fff000", "desc")), 1, 1, 20));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/tags")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("t1"));
    }

}
