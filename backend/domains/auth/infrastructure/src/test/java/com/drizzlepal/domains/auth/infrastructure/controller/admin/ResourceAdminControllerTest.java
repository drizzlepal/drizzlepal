package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.ResourceAppDto;
import com.drizzlepal.domains.auth.application.service.ResourceAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.ResourceAdminInfraController;
import com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication;
import com.drizzlepal.domains.common.domain.repository.PageResult;

@WebMvcTest(controllers = ResourceAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class ResourceAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 14, 10, 0, 0);
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 14, 11, 0, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ResourceAppService resourceAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void findAll_shouldReturn200() throws Exception {
        ResourceAppDto resource = new ResourceAppDto("api.admin.roles.page", "API", "roles-page", CREATED_AT,
                UPDATED_AT, "admin-1", "admin-1", true, "tag-1");
        when(resourceAdminService.findAll("admin-1")).thenReturn(List.of(resource));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("operatorId", "admin-1");
        TestIo.output("resourcesSize", 1);
        TestIo.output("firstResourceId", resource.getId());
        mockMvc.perform(get("/api/admin/resources/all")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("api.admin.roles.page"))
                .andExpect(jsonPath("$[0].type").value("API")).andExpect(jsonPath("$[0].name").value("roles-page"))
                .andExpect(jsonPath("$[0].tagId").value("tag-1"));
    }

    @Test
    void page_shouldReturn200() throws Exception {
        ResourceAppDto resource = new ResourceAppDto("menu.admin.roles", "MENU", "roles-menu", CREATED_AT, UPDATED_AT,
                "admin-1", "admin-2", false, null);
        PageResult<ResourceAppDto> page = new PageResult<>(List.of(resource), 1L, 1, 20);
        when(resourceAdminService.page(any(), any(), any())).thenReturn(page);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-2"));

        TestIo.input("page", 1);
        TestIo.input("size", 20);
        TestIo.output("total", 1L);
        TestIo.output("firstRecordId", "menu.admin.roles");
        mockMvc.perform(get("/api/admin/resources").param("page", "1").param("size", "20")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records.size()").value(1))
                .andExpect(jsonPath("$.page").value(1)).andExpect(jsonPath("$.size").value(20));
    }

}
