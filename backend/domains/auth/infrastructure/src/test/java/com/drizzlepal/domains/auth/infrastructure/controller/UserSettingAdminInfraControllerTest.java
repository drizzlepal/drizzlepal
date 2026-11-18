package com.drizzlepal.domains.auth.infrastructure.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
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

@WebMvcTest(controllers = UserSettingAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class UserSettingAdminInfraControllerTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 18, 10, 0, 0);

    private static final String KEY = "auth.security.loginIpWhitelist";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SettingValueAppService settingValueService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @MockitoBean
    private AuthorizationAppService authorizationService;

    private SettingAppDto setting(String valueJson) {
        return new SettingAppDto("sv-u1-login-ip", KEY, "登录 IP 白名单", null, SettingTypeDomainEnum.STRING, null,
                null, false, 4, null, "SYSTEM", "SYSTEM", NOW, NOW, valueJson);
    }

    @Test
    void get_shouldReturnUserSetting() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin"));
        when(settingValueService.getUserSetting(KEY, "u1")).thenReturn(setting("10.0.0.0/8"));

        TestIo.input("userId", "u1");
        TestIo.output("key", KEY);
        mockMvc.perform(get("/api/admin/user-settings/u1/" + KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.value").value("10.0.0.0/8"));

        verify(authorizationService).ensureResourceGranted("admin", "api.admin.users.detail");
    }

    @Test
    void update_shouldPersistAsJsonString() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin"));
        when(settingValueService.updateUserSetting(eq(KEY), any(), eq("u1"))).thenReturn(setting("\"10.0.0.0/8\""));

        TestIo.input("value", "10.0.0.0/8");
        TestIo.output("userId", "u1");
        mockMvc.perform(put("/api/admin/user-settings/u1/" + KEY).contentType(MediaType.APPLICATION_JSON)
                .content("{\"value\":\"10.0.0.0/8\"}")).andExpect(status().isOk());

        verify(authorizationService).ensureResourceGranted("admin", "api.admin.users.update");
        verify(settingValueService).updateUserSetting(KEY, "\"10.0.0.0/8\"", "u1");
    }

}
