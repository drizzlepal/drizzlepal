package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.domains.auth.application.dto.UserAppDto;
import com.drizzlepal.domains.auth.application.service.UserAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.UserAdminInfraController;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(UserAdminInfraController.class)
class UserAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 12, 10, 0, 0);
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 12, 11, 0, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserAppService userAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void create_shouldReturn200() throws Exception {
        UserAppDto result = new UserAppDto("user-1", "testuser", "test@example.com", "13800138000", "ACTIVE",
                Set.of("role-1"), CREATED_AT, UPDATED_AT, "admin-1", "admin-1", false);
        when(userAdminService.create(any(), any())).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-1"));

        String body = objectMapper
                .writeValueAsString(Map.of("id", "user-1", "username", "testuser", "password", "pass123", "email",
                        "test@example.com", "mobile", "13800138000", "status", "ACTIVE", "roleIds", List.of("role-1")));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("id", "user-1");
        TestIo.output("username", "testuser");
        TestIo.output("createdBy", "admin-1");
        TestIo.output("createdAt", CREATED_AT);
        mockMvc.perform(post("/api/admin/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("user-1"))
                .andExpect(jsonPath("$.username").value("testuser")).andExpect(jsonPath("$.createdBy").value("admin-1"))
                .andExpect(jsonPath("$.createdAt").value("2026-08-12T10:00:00"));
    }

    @Test
    void update_shouldReturn200() throws Exception {
        UserAppDto result = new UserAppDto("user-1", "testuser", "updated@example.com", "13800138000", "ACTIVE",
                Set.of("role-1"), CREATED_AT, UPDATED_AT, "admin-1", "admin-2", false);
        when(userAdminService.update(any(), any())).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-2"));

        String body = objectMapper.writeValueAsString(Map.of("email", "updated@example.com", "mobile", "13800138000",
                "status", "ACTIVE", "roleIds", List.of("role-1")));

        TestIo.input("userId", "user-1");
        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("email", "updated@example.com");
        TestIo.output("updatedBy", "admin-2");
        mockMvc.perform(put("/api/admin/users/user-1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("updated@example.com"))
                .andExpect(jsonPath("$.updatedBy").value("admin-2"))
                .andExpect(jsonPath("$.updatedAt").value("2026-08-12T11:00:00"));
    }

    @Test
    void update_shouldAllowMissingEmailAndMobile() throws Exception {
        UserAppDto result = new UserAppDto("user-1", "testuser", null, null, "ACTIVE", Set.of("role-1"), CREATED_AT,
                UPDATED_AT, "admin-1", "admin-2", false);
        when(userAdminService.update(any(), any())).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-2"));

        String body = objectMapper.writeValueAsString(Map.of("status", "ACTIVE", "roleIds", List.of("role-1")));

        TestIo.input("userId", "user-1");
        TestIo.output("status", 200);
        mockMvc.perform(put("/api/admin/users/user-1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("user-1"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void findById_shouldReturn200() throws Exception {
        UserAppDto result = new UserAppDto("user-1", "testuser", "test@example.com", "13800138000", "ACTIVE",
                Set.of("role-1"), CREATED_AT, UPDATED_AT, "admin-1", "admin-2", false);
        when(userAdminService.findById("user-1", "admin-2")).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-2"));

        TestIo.input("userId", "user-1");
        TestIo.output("status", 200);
        TestIo.output("id", "user-1");
        TestIo.output("username", "testuser");
        mockMvc.perform(get("/api/admin/users/user-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("user-1")).andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.createdBy").value("admin-1"));
    }

    @Test
    void page_shouldReturn200() throws Exception {
        UserAppDto userResult = new UserAppDto("user-1", "testuser", "test@example.com", "13800138000", "ACTIVE",
                Set.of("role-1"), CREATED_AT, UPDATED_AT, "admin-1", "admin-1", false);
        PageResult<UserAppDto> page = new PageResult<>(List.of(userResult), 1L, 1, 20);
        when(userAdminService.page(any(Pageable.class), any(), any())).thenReturn(page);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-2"));

        TestIo.input("page", 1);
        TestIo.input("size", 20);
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        TestIo.output("firstRecordId", "user-1");
        mockMvc.perform(get("/api/admin/users").param("page", "1").param("size", "20")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id").value("user-1"));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        doNothing().when(userAdminService).delete("user-1", "admin-2");
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-2"));

        TestIo.input("userId", "user-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/admin/users/user-1")).andExpect(status().isNoContent());

        verify(userAdminService).delete("user-1", "admin-2");
    }

    @Test
    void activate_shouldReturn200() throws Exception {
        UserAppDto result = new UserAppDto("user-1", "testuser", "test@example.com", "13800138000", "ACTIVE",
                Set.of("role-1"), CREATED_AT, UPDATED_AT, "admin-1", "admin-2", false);
        when(userAdminService.activate("user-1", "admin-2")).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-2"));

        TestIo.input("userId", "user-1");
        TestIo.output("status", 200);
        TestIo.output("resultStatus", "ACTIVE");
        mockMvc.perform(post("/api/admin/users/user-1/activate")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("user-1")).andExpect(jsonPath("$.status").value("ACTIVE"));
        verify(userAdminService).activate("user-1", "admin-2");
    }

    @Test
    void deactivateLockUnlock_shouldReturn200() throws Exception {
        UserAppDto inactive = new UserAppDto("user-1", "testuser", "test@example.com", "13800138000", "INACTIVE",
                Set.of("role-1"), CREATED_AT, UPDATED_AT, "admin-1", "admin-2", false);
        UserAppDto locked = new UserAppDto("user-1", "testuser", "test@example.com", "13800138000", "LOCKED",
                Set.of("role-1"), CREATED_AT, UPDATED_AT, "admin-1", "admin-2", false);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-2"));
        when(userAdminService.deactivate("user-1", "admin-2")).thenReturn(inactive);
        when(userAdminService.lock("user-1", "admin-2")).thenReturn(locked);
        when(userAdminService.unlock("user-1", "admin-2")).thenReturn(inactive);

        TestIo.input("userId", "user-1");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/admin/users/user-1/deactivate")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
        mockMvc.perform(post("/api/admin/users/user-1/lock")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LOCKED"));
        mockMvc.perform(post("/api/admin/users/user-1/unlock")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
        verify(userAdminService).deactivate("user-1", "admin-2");
        verify(userAdminService).lock("user-1", "admin-2");
        verify(userAdminService).unlock("user-1", "admin-2");
    }

}
