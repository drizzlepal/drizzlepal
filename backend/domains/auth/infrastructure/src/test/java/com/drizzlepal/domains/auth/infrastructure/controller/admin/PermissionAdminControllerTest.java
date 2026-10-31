package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.PermissionAppDto;
import com.drizzlepal.domains.auth.application.service.PermissionAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.PermissionAdminInfraController;
import com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = PermissionAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class PermissionAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 14, 10, 0, 0);
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 14, 11, 0, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PermissionAppService permissionAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void create_shouldReturn200() throws Exception {
        PermissionAppDto result = new PermissionAppDto("perm-1", "用户管理", Set.of("api.admin.users.page"), CREATED_AT,
                UPDATED_AT, "admin-1", "admin-1", false);
        when(permissionAdminService.create(any(), any())).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        String body = objectMapper.writeValueAsString(
                Map.of("id", "perm-1", "name", "用户管理", "resourceIds", List.of("api.admin.users.page")));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("id", result.getId());
        TestIo.output("name", result.getName());
        TestIo.output("resourceIds", result.getResourceIds());
        mockMvc.perform(post("/api/admin/permissions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("perm-1"))
                .andExpect(jsonPath("$.name").value("用户管理"))
                .andExpect(jsonPath("$.resourceIds[0]").value("api.admin.users.page"))
                .andExpect(jsonPath("$.createdAt").value("2026-08-14T10:00:00"));
    }

    @Test
    void page_shouldReturnEmpty200() throws Exception {
        PageResult<PermissionAppDto> page = new PageResult<>(List.of(), 0L, 1, 20);
        when(permissionAdminService.page(any(), any(), any())).thenReturn(page);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("page", 1);
        TestIo.input("size", 20);
        TestIo.input("keyword", "not-exist");
        TestIo.output("total", 0L);
        TestIo.output("recordsSize", 0);
        mockMvc.perform(
                get("/api/admin/permissions").param("page", "1").param("size", "20").param("keyword", "not-exist"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.records").isEmpty());
    }

}
