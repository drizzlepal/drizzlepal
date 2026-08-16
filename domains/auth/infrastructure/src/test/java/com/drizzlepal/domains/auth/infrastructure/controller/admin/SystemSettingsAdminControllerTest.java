package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.admin.SystemSettingAdminService;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(SystemSettingsAdminController.class)
class SystemSettingsAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SystemSettingAdminService systemSettingAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void getSystemSettingsShouldReturn200() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));
        when(systemSettingAdminService.getSystemSetting("ui.appearance", "admin-1"))
                .thenReturn(new SettingResult("ui.appearance", "SYSTEM", null, "{\"themeMode\":\"dark\"}", "admin-1",
                        "admin-1", LocalDateTime.of(2026, 8, 14, 9, 0), LocalDateTime.of(2026, 8, 14, 9, 30)));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/system-settings/ui.appearance")).andExpect(status().isOk())
                .andExpect(jsonPath("$.scopeType").value("SYSTEM"))
                .andExpect(jsonPath("$.value.themeMode").value("dark"));
    }

    @Test
    void updateSystemSettingsShouldReturn200() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));
        when(systemSettingAdminService.updateSystemSetting(any(), any()))
                .thenReturn(new SettingResult("ui.appearance", "SYSTEM", null, "{\"themeMode\":\"dark\"}", "admin-1",
                        "admin-1", LocalDateTime.of(2026, 8, 14, 9, 0), LocalDateTime.of(2026, 8, 14, 9, 30)));

        String body = objectMapper.writeValueAsString(Map.of("value", Map.of("themeMode", "dark")));
        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(
                put("/api/admin/system-settings/ui.appearance").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.value.themeMode").value("dark"));
    }

}
