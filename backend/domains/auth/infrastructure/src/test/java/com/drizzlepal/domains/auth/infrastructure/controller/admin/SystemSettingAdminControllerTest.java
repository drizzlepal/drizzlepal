package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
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
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.SettingValueAppService;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.infrastructure.controller.SystemSettingAdminInfraController;
import com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = SystemSettingAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class SystemSettingAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 14, 10, 0, 0);
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 14, 11, 0, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SettingValueAppService settingValueService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @MockitoBean
    private AuthorizationAppService authorizationService;

    @Test
    void get_shouldReturn200() throws Exception {
        SettingAppDto result = new SettingAppDto("setting-1", "ui.theme", "界面主题", null, SettingTypeDomainEnum.STRING,
                null, null, false, 10, null, "admin-1", "admin-1", CREATED_AT, UPDATED_AT, "{\"color\":\"light\"}");
        when(settingValueService.getSystemSetting("ui.theme")).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("key", "ui.theme");
        TestIo.output("key", result.code());
        TestIo.output("value", result.valueJson());
        mockMvc.perform(get("/api/admin/system-settings/ui.theme")).andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("ui.theme"))
                .andExpect(jsonPath("$.value.color").value("light"));

        verify(authorizationService).ensureResourceGranted("admin-1", "api.admin.system-settings.detail");
    }

    @Test
    void update_shouldReturn200() throws Exception {
        when(settingValueService.updateSystemSetting(eq("ui.theme"), any(), eq("admin-1"))).thenReturn(new SettingAppDto(
                "setting-1", "ui.theme", "界面主题", null, SettingTypeDomainEnum.STRING, null, null, false, 10, null,
                "admin-1", "admin-1", CREATED_AT, UPDATED_AT, "{\"color\":\"dark\"}"));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        String body = objectMapper.writeValueAsString(Map.of("value", Map.of("color", "dark")));

        TestIo.input("key", "ui.theme");
        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc
                .perform(put("/api/admin/system-settings/ui.theme").contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.key").value("ui.theme"))
                .andExpect(jsonPath("$.value.color").value("dark"));

        verify(authorizationService).ensureResourceGranted("admin-1", "api.admin.system-settings.update");
    }

}
