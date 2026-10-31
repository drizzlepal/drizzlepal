package com.drizzlepal.domains.auth.infrastructure.controller;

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
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.EffectiveSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.EffectiveSettingsAppDto;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.application.service.SettingValueAppService;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = SettingValueInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class SettingValueControllerTest {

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

    @Test
    void getMySetting_shouldReturn200() throws Exception {
        SettingAppDto result = new SettingAppDto("setting-1", "ui.theme", "界面主题", null, SettingTypeDomainEnum.STRING,
                null, null, false, 10, null, "user-1", "user-1", CREATED_AT, UPDATED_AT, "{\"color\":\"blue\"}");
        when(settingValueService.getUserSetting("ui.theme", "user-1")).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        TestIo.input("key", "ui.theme");
        TestIo.output("key", result.code());
        TestIo.output("value", result.valueJson());
        mockMvc.perform(get("/api/users/me/settings/ui.theme")).andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("ui.theme"))
                .andExpect(jsonPath("$.value.color").value("blue"))
                .andExpect(jsonPath("$.updatedAt").value("2026-08-14T11:00:00"));
    }

    @Test
    void updateMySetting_shouldReturn200() throws Exception {
        when(settingValueService.updateUserSetting(any(), any(), any())).thenReturn(new SettingAppDto("setting-1",
                "ui.theme", "界面主题", null, SettingTypeDomainEnum.STRING, null, null, false, 10, null, "user-1",
                "user-1", CREATED_AT, UPDATED_AT, "{}"));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        String body = objectMapper.writeValueAsString(Map.of("value", Map.of("color", "dark")));

        TestIo.input("key", "ui.theme");
        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("valueColor", "dark");
        mockMvc.perform(put("/api/users/me/settings/ui.theme").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.key").value("ui.theme"))
                .andExpect(jsonPath("$.value.color").value("dark"))
                .andExpect(jsonPath("$.updatedAt").value("2026-08-14T11:00:00"));
    }

    @Test
    void getEffectiveSettings_shouldReturn200() throws Exception {
        when(settingValueService.getEffectiveSettings("user-1"))
                .thenReturn(new EffectiveSettingsAppDto(Map.of("ui.theme", "{\"color\":\"blue\"}")));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        TestIo.input("userId", "user-1");
        TestIo.output("themeColor", "blue");
        mockMvc.perform(get("/api/settings/effective")).andExpect(status().isOk())
                .andExpect(jsonPath("$['ui.theme'].color").value("blue"));
    }

    @Test
    void getEffectiveSetting_shouldReturn200() throws Exception {
        when(settingValueService.getEffectiveSetting("ui.theme", "user-1"))
                .thenReturn(new EffectiveSettingAppDto("ui.theme", "{\"color\":\"dark\"}"));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        TestIo.input("key", "ui.theme");
        TestIo.output("status", 200);
        TestIo.output("value", "{\"color\":\"dark\"}");
        mockMvc.perform(get("/api/settings/ui.theme/effective")).andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("ui.theme")).andExpect(jsonPath("$.value.color").value("dark"));
    }

}
