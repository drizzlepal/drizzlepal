package com.drizzlepal.domains.auth.infrastructure.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.dto.ProfileAppDto;
import com.drizzlepal.domains.auth.application.dto.SessionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateProfileAppDto;
import com.drizzlepal.domains.auth.application.service.ProfileAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.request.ChangePasswordInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.UpdateProfileInfraRequest;
import com.drizzlepal.commons.test.TestIo;

/** 个人中心控制器纯 Java 单测（不依赖 Spring 上下文，直接实例化并调用方法）。 */
class ProfileInfraControllerTest {

    private ProfileAppService profileAppService = mock(ProfileAppService.class);
    private TokenCodec tokenCodec = mock(TokenCodec.class);
    private ProfileInfraController controller = new ProfileInfraController(profileAppService, tokenCodec);

    private AccessToken token() {
        return new AccessToken("user-1", "session-1", "user1",
                LocalDateTime.of(2026, 8, 12, 10, 0),
                LocalDateTime.of(2026, 8, 13, 10, 0));
    }

    private MockHttpServletRequest requestWithToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");
        return request;
    }

    @Test
    void getProfile_shouldReturnOk() {
        ProfileAppDto dto = new ProfileAppDto("user-1", "user1", "张三", "z@test.com", "13800000000",
                "avatar.png", "简介", null);
        when(tokenCodec.decode("valid-token")).thenReturn(token());
        when(profileAppService.getProfile("user-1")).thenReturn(dto);

        TestIo.input("action", "getProfile");
        var result = controller.getProfile(requestWithToken());
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
        assertEquals("user-1", result.getBody().getUserId());
        assertEquals("user1", result.getBody().getUsername());
    }

    @Test
    void updateProfile_shouldReturnOk() {
        UpdateProfileInfraRequest request = new UpdateProfileInfraRequest();
        request.setNickname("新名称");
        request.setEmail("new@test.com");
        request.setMobile("13900000000");
        request.setBio("新简介");
        ProfileAppDto dto = new ProfileAppDto("user-1", "user1", "新名称", "new@test.com", "13900000000",
                "avatar.png", "新简介", null);
        when(tokenCodec.decode("valid-token")).thenReturn(token());
        when(profileAppService.updateProfile(anyString(), any(UpdateProfileAppDto.class))).thenReturn(dto);

        TestIo.input("action", "updateProfile");
        var result = controller.updateProfile(request, requestWithToken());
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

    @Test
    void changePassword_shouldReturnNoContent() {
        ChangePasswordInfraRequest request = new ChangePasswordInfraRequest();
        request.setOldPassword("old123");
        request.setNewPassword("new123456");
        when(tokenCodec.decode("valid-token")).thenReturn(token());

        TestIo.input("action", "changePassword");
        var result = controller.changePassword(request, requestWithToken());
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(204, result.getStatusCode().value());
    }

    @Test
    void listSessions_shouldReturnOk() {
        SessionAppDto session = new SessionAppDto("session-1", "web", "device-1", "1.2.3.4",
                "Mozilla/5.0", true, "2026-08-12T10:00:00", "2026-08-12T10:30:00", "2026-08-13T10:00:00");
        when(tokenCodec.decode("valid-token")).thenReturn(token());
        when(profileAppService.listSessions("user-1", "session-1")).thenReturn(List.of(session));

        TestIo.input("action", "listSessions");
        var result = controller.listSessions(requestWithToken());
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
        assertEquals(1, result.getBody().size());
    }

    @Test
    void revokeSession_shouldReturnNoContent() {
        when(tokenCodec.decode("valid-token")).thenReturn(token());

        TestIo.input("action", "revokeSession");
        var result = controller.revokeSession("session-2", requestWithToken());
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(204, result.getStatusCode().value());
    }

    @Test
    void getProfile_withoutToken_shouldThrow() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        TestIo.input("action", "getProfile_noToken");
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> controller.getProfile(request));
    }

    @Test
    void updateProfile_withoutToken_shouldThrow() {
        UpdateProfileInfraRequest request = new UpdateProfileInfraRequest();
        MockHttpServletRequest requestNoToken = new MockHttpServletRequest();
        TestIo.input("action", "updateProfile_noToken");
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> controller.updateProfile(request, requestNoToken));
    }

    @Test
    void updateAvatar_shouldReturnOk() {
        ProfileAppDto dto = new ProfileAppDto("user-1", "user1", "张三", "z@test.com", "13800000000",
                "avatar.png", "简介", null);
        when(tokenCodec.decode("valid-token")).thenReturn(token());
        when(profileAppService.updateAvatar(anyString(), anyString(), anyString(),
                any(InputStream.class), anyLong())).thenReturn(dto);

        MockMultipartFile file = new MockMultipartFile("file", "avatar.png",
                "image/png", "fake-image".getBytes(StandardCharsets.UTF_8));

        TestIo.input("action", "updateAvatar");
        var result = controller.updateAvatar(file, requestWithToken());
        TestIo.output("status", result.getStatusCode().value());

        assertEquals(200, result.getStatusCode().value());
    }

}
