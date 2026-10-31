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
import com.drizzlepal.domains.auth.application.dto.RoleAppDto;
import com.drizzlepal.domains.auth.application.service.RoleAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.RoleAdminInfraController;
import com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = RoleAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class RoleAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 14, 10, 0, 0);
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 14, 11, 0, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RoleAppService roleAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void create_shouldReturn200() throws Exception {
        RoleAppDto result = new RoleAppDto("role-1", "管理员", "ACTIVE", Set.of("perm-1"), CREATED_AT, UPDATED_AT,
                "admin-1", "admin-1", false);
        when(roleAdminService.create(any(), any())).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        String body = objectMapper
                .writeValueAsString(Map.of("id", "role-1", "name", "管理员", "permissionIds", List.of("perm-1")));

        TestIo.input("body", body);
        RoleAppDto output = new RoleAppDto(result.getId(), result.getName(), result.getStatus(),
                result.getPermissionIds(), result.getCreatedAt(), result.getUpdatedAt(), result.getCreatedBy(),
                result.getUpdatedBy(), result.isBuiltIn());
        TestIo.output("role", output);
        mockMvc.perform(post("/api/admin/roles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("role-1"))
                .andExpect(jsonPath("$.name").value("管理员")).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.permissionIds[0]").value("perm-1"))
                .andExpect(jsonPath("$.createdBy").value("admin-1"))
                .andExpect(jsonPath("$.createdAt").value("2026-08-14T10:00:00"));
    }

    @Test
    void page_shouldReturn200() throws Exception {
        RoleAppDto record = new RoleAppDto("role-1", "管理员", "ACTIVE", Set.of("perm-1"), CREATED_AT, UPDATED_AT,
                "admin-1", "admin-1", false);
        PageResult<RoleAppDto> page = new PageResult<>(List.of(record), 1L, 1, 20);
        when(roleAdminService.page(any(), any(), any())).thenReturn(page);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("page", 1);
        TestIo.input("size", 20);
        TestIo.output("total", 1L);
        mockMvc.perform(get("/api/admin/roles").param("page", "1").param("size", "20")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id").value("role-1"))
                .andExpect(jsonPath("$.records[0].name").value("管理员"));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        doNothing().when(roleAdminService).delete("role-1", "admin-1");
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("roleId", "role-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/admin/roles/role-1")).andExpect(status().isNoContent());

        verify(roleAdminService).delete("role-1", "admin-1");
    }

}
