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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.service.SettingService;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingResult;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(UserSettingsController.class)
class UserSettingsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SettingService settingService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void getEffectiveSettingsShouldReturn200() throws Exception {
        when(settingService.getEffectiveSetting("ui.appearance", null))
                .thenReturn(new EffectiveSettingResult("ui.appearance", "{\"themeMode\":\"dark\"}"));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/settings/ui.appearance/effective")).andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("ui.appearance"))
                .andExpect(jsonPath("$.value.themeMode").value("dark"));
    }

    @Test
    void getAllEffectiveSettingsShouldReturn200() throws Exception {
        when(settingService.getEffectiveSettings("user-1"))
                .thenReturn(new com.drizzlepal.domains.auth.application.service.result.EffectiveSettingsResult(
                        Map.of("ui.appearance", "{\"themeMode\":\"dark\"}", "integration.openai",
                                "{\"baseUrl\":\"https://api.openai.com\"}")));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        TestIo.input("userId", "user-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/settings/effective")).andExpect(status().isOk())
                .andExpect(jsonPath("$.settings['ui.appearance'].themeMode").value("dark"))
                .andExpect(jsonPath("$.settings['integration.openai'].baseUrl").value("https://api.openai.com"));
    }

    @Test
    void getCurrentUserSettingsShouldReturn200() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(settingService.getCurrentUserSetting("ui.appearance", "user-1"))
                .thenReturn(new SettingResult("ui.appearance", "USER", "user-1", "{\"themeMode\":\"dark\"}", "user-1",
                        "user-1", LocalDateTime.of(2026, 8, 14, 10, 0), LocalDateTime.of(2026, 8, 14, 10, 30)));

        TestIo.input("userId", "user-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/users/me/settings/ui.appearance")).andExpect(status().isOk())
                .andExpect(jsonPath("$.scopeType").value("USER"))
                .andExpect(jsonPath("$.value.themeMode").value("dark"));
    }

    @Test
    void updateCurrentUserSettingsShouldReturn200() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(settingService.updateCurrentUserSetting(any(), any()))
                .thenReturn(new SettingResult("ui.appearance", "USER", "user-1", "{\"themeMode\":\"dark\"}", "user-1",
                        "user-1", LocalDateTime.of(2026, 8, 14, 10, 0), LocalDateTime.of(2026, 8, 14, 10, 30)));

        String body = objectMapper.writeValueAsString(Map.of("value", Map.of("themeMode", "dark")));
        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(
                put("/api/users/me/settings/ui.appearance").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.value.themeMode").value("dark"));
    }

}
