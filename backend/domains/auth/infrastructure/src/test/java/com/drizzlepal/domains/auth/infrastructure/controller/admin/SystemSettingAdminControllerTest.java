package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;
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
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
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

    @Test
    void get_shouldReturn200() throws Exception {
        SettingAppDto result = new SettingAppDto("setting-1", "ui.theme", "界面主题", null, SettingTypeDomainEnum.STRING,
                null, null, false, 10, null, "admin-1", "admin-1", CREATED_AT, UPDATED_AT, "{\"color\":\"light\"}");
        when(settingValueService.getSystemSetting("ui.theme")).thenReturn(result);

        TestIo.input("key", "ui.theme");
        TestIo.output("key", result.getCode());
        TestIo.output("value", result.getValueJson());
        mockMvc.perform(get("/api/admin/system-settings/ui.theme")).andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value("ui.theme")).andExpect(jsonPath("$.value.color").value("light"));
    }

    @Test
    void update_shouldReturn200() throws Exception {
        when(settingValueService.updateSystemSetting(eq("ui.theme"), any(), eq("admin-1")))
                .thenReturn(new SettingAppDto("setting-1", "ui.theme", "界面主题", null, SettingTypeDomainEnum.STRING, null,
                        null, false, 10, null, "admin-1", "admin-1", CREATED_AT, UPDATED_AT, "{\"color\":\"dark\"}"));
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin-1"));

        String body = objectMapper.writeValueAsString(Map.of("value", Map.of("color", "dark")));

        TestIo.input("key", "ui.theme");
        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(
                put("/api/admin/system-settings/ui.theme").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.key").value("ui.theme"))
                .andExpect(jsonPath("$.value.color").value("dark"));
    }

    @Test
    void endpoints_shouldDeclareRequiredPermissions() {
        TestIo.input("annotations", "Controller 方法上的 @RequirePermission");

        assertPermissions("get", "api.admin.system-settings.detail");
        assertPermissions("update", "api.admin.system-settings.update");

        TestIo.output("annotations", "2 endpoints verified");
    }

    private static void assertPermissions(String methodName, String... expected) {
        Method method = Arrays.stream(SystemSettingAdminInfraController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName)).findFirst()
                .orElseThrow(() -> new AssertionError("方法不存在: " + methodName));
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);
        assertNotNull(annotation, methodName + " 缺少 @RequirePermission");
        assertArrayEquals(expected, annotation.value(), methodName + " 权限码不匹配");
    }

}
