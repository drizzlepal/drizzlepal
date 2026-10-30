package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.DataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.service.DataPermissionPolicyAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.DataPermissionPolicyAdminInfraController;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(DataPermissionPolicyAdminInfraController.class)
class DataPermissionPolicyAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 13, 10, 0, 0);
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 13, 11, 0, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DataPermissionPolicyAppService dataPermissionPolicyAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void createShouldReturn200() throws Exception {
        DataPermissionPolicyAppDto result = new DataPermissionPolicyAppDto("policy-1", "role-1", "api.admin.tags.page",
                "TAG_ID_WHITELIST", List.of("tag-1"), CREATED_AT, UPDATED_AT, "admin-1", "admin-1");
        when(dataPermissionPolicyAdminService.create(any(), any())).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-1"));

        String body = objectMapper.writeValueAsString(Map.of("id", "policy-1", "roleId", "role-1", "resourceId",
                "api.admin.tags.page", "scopeType", "TAG_ID_WHITELIST", "scopeValues", List.of("tag-1")));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("id", "policy-1");
        mockMvc.perform(
                post("/api/admin/data-permission-policies").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("policy-1"))
                .andExpect(jsonPath("$.scopeType").value("TAG_ID_WHITELIST"))
                .andExpect(jsonPath("$.scopeValues[0]").value("tag-1"));
    }

    @Test
    void findPageShouldReturn200() throws Exception {
        DataPermissionPolicyAppDto record = new DataPermissionPolicyAppDto("policy-1", "role-1", "api.admin.tags.page",
                "SELF", List.of(), CREATED_AT, UPDATED_AT, "admin-1", "admin-1");
        PageResult<DataPermissionPolicyAppDto> page = new PageResult<>(List.of(record), 1L, 1, 20);
        when(dataPermissionPolicyAdminService.page(any(), any(), any(), any())).thenReturn(page);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-1"));

        TestIo.input("page", 1);
        TestIo.input("size", 20);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/admin/data-permission-policies").param("page", "1").param("size", "20"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("policy-1"));
    }

    @Test
    void updateShouldReturn200() throws Exception {
        DataPermissionPolicyAppDto result = new DataPermissionPolicyAppDto("policy-1", "role-1", "api.admin.tags.page",
                "SELF", List.of(), CREATED_AT, UPDATED_AT, "admin-1", "admin-2");
        when(dataPermissionPolicyAdminService.update(any(), any())).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-2"));

        String body = objectMapper.writeValueAsString(Map.of("roleId", "role-1", "resourceId", "api.admin.tags.page",
                "scopeType", "SELF", "scopeValues", List.of()));

        TestIo.input("policyId", "policy-1");
        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("scopeType", "SELF");
        mockMvc.perform(put("/api/admin/data-permission-policies/policy-1").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value("policy-1"))
                .andExpect(jsonPath("$.scopeType").value("SELF")).andExpect(jsonPath("$.updatedBy").value("admin-2"));
    }

    @Test
    void findByIdShouldReturn200() throws Exception {
        DataPermissionPolicyAppDto result = new DataPermissionPolicyAppDto("policy-1", "role-1", "api.admin.tags.page",
                "TAG_CATEGORY_ID_BLACKLIST", List.of("c2"), CREATED_AT, UPDATED_AT, "admin-1", "admin-2");
        when(dataPermissionPolicyAdminService.findById("policy-1", "admin-2")).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-2"));

        TestIo.input("policyId", "policy-1");
        TestIo.output("status", 200);
        TestIo.output("scopeType", "TAG_CATEGORY_ID_BLACKLIST");
        mockMvc.perform(get("/api/admin/data-permission-policies/policy-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("policy-1"))
                .andExpect(jsonPath("$.scopeType").value("TAG_CATEGORY_ID_BLACKLIST"))
                .andExpect(jsonPath("$.scopeValues[0]").value("c2"));
    }

    @Test
    void deleteShouldReturn204() throws Exception {
        doNothing().when(dataPermissionPolicyAdminService).delete("policy-1", "admin-1");
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin-1"));

        TestIo.input("policyId", "policy-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/admin/data-permission-policies/policy-1")).andExpect(status().isNoContent());

        verify(dataPermissionPolicyAdminService).delete("policy-1", "admin-1");
    }
}
