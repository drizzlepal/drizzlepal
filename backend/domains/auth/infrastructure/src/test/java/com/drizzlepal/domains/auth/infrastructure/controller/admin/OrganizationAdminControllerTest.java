package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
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
import com.drizzlepal.domains.auth.application.dto.OrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.OrganizationNodeAppDto;
import com.drizzlepal.domains.auth.application.service.OrganizationAppService;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.auth.infrastructure.controller.OrganizationAdminInfraController;
import com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = OrganizationAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class OrganizationAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 14, 10, 0, 0);
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 14, 11, 0, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrganizationAppService organizationAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void create_shouldReturn200() throws Exception {
        OrganizationAppDto result = new OrganizationAppDto("org-1", "总部", null, 1,
                OrganizationStatusDomainEnum.ACTIVE, "集团总部", List.of("tag-1"), CREATED_AT, UPDATED_AT, "admin-1",
                "admin-1");
        when(organizationAdminService.create(any(), any())).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        String body = objectMapper.writeValueAsString(Map.of("id", "org-1", "name", "总部", "sort", 1, "description",
                "集团总部", "tagIds", List.of("tag-1")));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("id", result.getId());
        TestIo.output("name", result.getName());
        TestIo.output("status", result.getStatus().name());
        mockMvc.perform(post("/api/admin/organizations").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("org-1"))
                .andExpect(jsonPath("$.name").value("总部")).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.sort").value(1))
                .andExpect(jsonPath("$.tagIds[0]").value("tag-1"))
                .andExpect(jsonPath("$.createdAt").value("2026-08-14T10:00:00"));
    }

    @Test
    void findTree_shouldReturn200() throws Exception {
        OrganizationAppDto child = new OrganizationAppDto("org-2", "研发部", "org-1", 1,
                OrganizationStatusDomainEnum.ACTIVE, null, List.of(), CREATED_AT, UPDATED_AT, "admin-1", "admin-1");
        OrganizationNodeAppDto childNode = new OrganizationNodeAppDto(child.getId(), child.getName(),
                child.getParentId(), child.getSort(), child.getStatus(), child.getDescription(), child.getTagIds(),
                child.getCreatedAt(), child.getUpdatedAt(), child.getCreatedBy(), child.getUpdatedBy(), List.of());
        OrganizationNodeAppDto root = new OrganizationNodeAppDto("org-1", "总部", null, 0,
                OrganizationStatusDomainEnum.ACTIVE, "集团总部", List.of(), CREATED_AT, UPDATED_AT, "admin-1", "admin-1",
                List.of(childNode));
        when(organizationAdminService.findTree("admin-1")).thenReturn(List.of(root));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("operatorId", "admin-1");
        TestIo.output("rootId", root.getId());
        TestIo.output("childId", childNode.getId());
        mockMvc.perform(get("/api/admin/organizations/tree")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("org-1")).andExpect(jsonPath("$[0].name").value("总部"))
                .andExpect(jsonPath("$[0].children[0].id").value("org-2"))
                .andExpect(jsonPath("$[0].children[0].parentId").value("org-1"));
    }

    @Test
    void page_shouldReturn200() throws Exception {
        OrganizationAppDto record = new OrganizationAppDto("org-1", "总部", null, 1, OrganizationStatusDomainEnum.ACTIVE,
                "集团总部", List.of(), CREATED_AT, UPDATED_AT, "admin-1", "admin-1");
        PageResult<OrganizationAppDto> page = new PageResult<>(List.of(record), 1L, 1, 20);
        when(organizationAdminService.page(any(), any(), any())).thenReturn(page);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("page", 1);
        TestIo.input("size", 20);
        TestIo.output("total", 1L);
        mockMvc.perform(get("/api/admin/organizations").param("page", "1").param("size", "20"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("org-1"));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        doNothing().when(organizationAdminService).delete("org-1", "admin-1");
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("organizationId", "org-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/admin/organizations/org-1")).andExpect(status().isNoContent());

        verify(organizationAdminService).delete("org-1", "admin-1");
    }

}
