package com.drizzlepal.domains.auth.infrastructure.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.application.service.SettingValueAppService;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.infrastructure.controller.request.SettingValueInfraRequest;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** 设置值控制器 Web 层单测（SettingValueAppService 与 TokenContextProvider 全 Mock）。 */
@WebMvcTest(SettingValueInfraController.class)
class SettingValueInfraControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SettingValueAppService settingValueService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void getMySetting_shouldReturnOk() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        SettingAppDto dto = new SettingAppDto("id-1", "theme", "主题", "描述", SettingTypeDomainEnum.STRING,
                "{\"k\":\"v\"}", "placeholder", true, 1, List.of(), "admin", "admin",
                LocalDateTime.now(), LocalDateTime.now(), "{\"theme\":\"dark\"}");
        when(settingValueService.getUserSetting("theme", "user-1")).thenReturn(dto);

        TestIo.input("action", "getMySetting");
        mockMvc.perform(get("/api/users/me/settings/theme"))
                .andExpect(status().isOk());
        TestIo.output("status", 200);
    }

    @Test
    void updateMySetting_shouldReturnOk() throws Exception {
        ObjectNode valueNode = objectMapper.createObjectNode();
        valueNode.put("theme", "dark");
        SettingValueInfraRequest request = new SettingValueInfraRequest(valueNode);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        SettingAppDto dto = new SettingAppDto("id-1", "theme", "主题", "描述", SettingTypeDomainEnum.STRING,
                "{\"k\":\"v\"}", "placeholder", true, 1, List.of(), "admin", "admin",
                LocalDateTime.now(), LocalDateTime.now(), "{\"theme\":\"dark\"}");
        when(settingValueService.updateUserSetting(anyString(), anyString(), anyString())).thenReturn(dto);

        TestIo.input("action", "updateMySetting");
        mockMvc.perform(put("/api/users/me/settings/theme")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
        TestIo.output("status", 200);
    }

    @Test
    void getEffectiveSetting_shouldReturnOk() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        com.drizzlepal.domains.auth.application.dto.EffectiveSettingAppDto dto =
                new com.drizzlepal.domains.auth.application.dto.EffectiveSettingAppDto("theme", "{\"theme\":\"dark\"}");
        when(settingValueService.getEffectiveSetting("theme", "user-1")).thenReturn(dto);

        TestIo.input("action", "getEffectiveSetting");
        mockMvc.perform(get("/api/settings/theme/effective"))
                .andExpect(status().isOk());
        TestIo.output("status", 200);
    }

    @Test
    void getEffectiveSettings_shouldReturnOk() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        com.drizzlepal.domains.auth.application.dto.EffectiveSettingsAppDto dto =
                new com.drizzlepal.domains.auth.application.dto.EffectiveSettingsAppDto(Map.of("theme", "{\"theme\":\"dark\"}"));
        when(settingValueService.getEffectiveSettings("user-1")).thenReturn(dto);

        TestIo.input("action", "getEffectiveSettings");
        mockMvc.perform(get("/api/settings/effective"))
                .andExpect(status().isOk());
        TestIo.output("status", 200);
    }

}
