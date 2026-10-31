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
import com.drizzlepal.domains.auth.application.service.SettingAppService;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.infrastructure.controller.SettingAdminInfraController;
import com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = SettingAdminInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class SettingAdminControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 8, 14, 10, 0, 0);
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 8, 14, 11, 0, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SettingAppService settingAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    private SettingAppDto sampleSetting() {
        return new SettingAppDto("setting-1", "ui.theme", "界面主题", "全局界面主题", SettingTypeDomainEnum.SELECT,
                "[\"LIGHT\",\"DARK\"]", "请选择主题", true, 10, List.of("tag-1"), "admin-1", "admin-1", CREATED_AT,
                UPDATED_AT, null);
    }

    @Test
    void create_shouldReturn200() throws Exception {
        SettingAppDto result = sampleSetting();
        when(settingAdminService.create(any(), any())).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        String body = objectMapper.writeValueAsString(Map.of("code", "ui.theme", "name", "界面主题", "description",
                "全局界面主题", "settingType", "SELECT", "options", "[\"LIGHT\",\"DARK\"]", "placeholder", "请选择主题",
                "required", true, "sort", 10));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("code", result.code());
        TestIo.output("settingType", result.settingType().name());
        mockMvc.perform(post("/api/admin/settings").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("ui.theme"))
                .andExpect(jsonPath("$.name").value("界面主题"))
                .andExpect(jsonPath("$.settingType").value("SELECT"))
                .andExpect(jsonPath("$.required").value(true))
                .andExpect(jsonPath("$.tagIds[0]").value("tag-1"))
                .andExpect(jsonPath("$.createdAt").value("2026-08-14T10:00:00"));
    }

    @Test
    void findById_shouldReturn200() throws Exception {
        SettingAppDto result = sampleSetting();
        when(settingAdminService.findById("setting-1", "admin-1")).thenReturn(result);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("settingId", "setting-1");
        TestIo.output("status", 200);
        TestIo.output("code", result.code());
        TestIo.output("sort", result.sort());
        mockMvc.perform(get("/api/admin/settings/setting-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("setting-1")).andExpect(jsonPath("$.code").value("ui.theme"))
                .andExpect(jsonPath("$.options").value("[\"LIGHT\",\"DARK\"]"));
    }

    @Test
    void findAll_shouldReturn200() throws Exception {
        SettingAppDto result = sampleSetting();
        when(settingAdminService.findAll("admin-1")).thenReturn(List.of(result));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        TestIo.input("operatorId", "admin-1");
        TestIo.output("settingsSize", 1);
        TestIo.output("firstCode", result.code());
        mockMvc.perform(get("/api/admin/settings")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("ui.theme")).andExpect(jsonPath("$[0].id").value("setting-1"));
    }

}
