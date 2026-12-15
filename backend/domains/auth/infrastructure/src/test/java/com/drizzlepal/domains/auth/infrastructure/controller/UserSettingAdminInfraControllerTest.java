package com.drizzlepal.domains.auth.infrastructure.controller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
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

    private SettingAppDto setting(String valueJson) {
        return new SettingAppDto("sv-u1-login-ip", KEY, "登录 IP 白名单", null, SettingTypeDomainEnum.STRING, null,
                null, false, 4, null, "SYSTEM", "SYSTEM", NOW, NOW, valueJson);
    }

    @Test
    void get_shouldReturnUserSetting() throws Exception {
        when(settingValueService.getUserSetting(KEY, "u1")).thenReturn(setting("10.0.0.0/8"));

        TestIo.input("userId", "u1");
        TestIo.output("key", KEY);
        mockMvc.perform(get("/api/admin/user-settings/u1/" + KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.value").value("10.0.0.0/8"));
    }

    @Test
    void update_shouldPersistAsJsonString() throws Exception {
        when(settingValueService.updateUserSetting(eq(KEY), any(), eq("u1"))).thenReturn(setting("\"10.0.0.0/8\""));

        TestIo.input("value", "10.0.0.0/8");
        TestIo.output("userId", "u1");
        mockMvc.perform(put("/api/admin/user-settings/u1/" + KEY).contentType(MediaType.APPLICATION_JSON)
                .content("{\"value\":\"10.0.0.0/8\"}")).andExpect(status().isOk());

        verify(settingValueService).updateUserSetting(KEY, "\"10.0.0.0/8\"", "u1");
    }

    @Test
    void endpoints_shouldDeclareRequiredPermissions() {
        TestIo.input("annotations", "Controller 方法上的 @RequirePermission");

        assertPermissions("get", "api.admin.users.detail");
        assertPermissions("update", "api.admin.users.update");

        TestIo.output("annotations", "2 endpoints verified");
    }

    private static void assertPermissions(String methodName, String... expected) {
        Method method = Arrays.stream(UserSettingAdminInfraController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName)).findFirst()
                .orElseThrow(() -> new AssertionError("方法不存在: " + methodName));
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);
        assertNotNull(annotation, methodName + " 缺少 @RequirePermission");
        assertArrayEquals(expected, annotation.value(), methodName + " 权限码不匹配");
    }

}
