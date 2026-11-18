package com.drizzlepal.domains.auth.infrastructure.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.dto.AuthTokenAppDto;
import com.drizzlepal.domains.auth.application.dto.AuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.service.AuthAppService;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(AuthInfraController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthAppService authApplicationService;

    @MockitoBean
    private TokenCodec tokenCodec;

    @Test
    void login_shouldReturn200() throws Exception {
        AuthTokenAppDto result = new AuthTokenAppDto("user-1", "session-1", "access-token",
                LocalDateTime.now().plusMinutes(30), "refresh-token", LocalDateTime.now().plusDays(30));
        when(authApplicationService.login(any())).thenReturn(result);

        String body = objectMapper.writeValueAsString(Map.of("identifier", "testuser", "password", "pass123"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("userId", "user-1");
        TestIo.output("accessToken", "access-token");
        TestIo.output("refreshToken", "refresh-token");
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userId").value("user-1"))
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"));
    }

    @Test
    void refresh_shouldReturn200() throws Exception {
        AuthTokenAppDto result = new AuthTokenAppDto("user-1", "session-1", "new-access-token",
                LocalDateTime.now().plusMinutes(30), "new-refresh-token", LocalDateTime.now().plusDays(30));
        when(authApplicationService.refresh(any())).thenReturn(result);

        String body = objectMapper.writeValueAsString(Map.of("refreshToken", "some-refresh-token"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        TestIo.output("accessToken", "new-access-token");
        TestIo.output("refreshToken", "new-refresh-token");
        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").value("new-access-token"))
                .andExpect(jsonPath("$.refreshToken").value("new-refresh-token"));
    }

    @Test
    void logout_shouldReturn204() throws Exception {
        AccessToken payload = new AccessToken("user-1", "session-1", "testuser", LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().plusMinutes(25));
        when(tokenCodec.decode(anyString())).thenReturn(payload);

        TestIo.input("accessToken", "test-access-token");
        TestIo.output("status", 204);
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer test-access-token"))
                .andExpect(status().isNoContent());

        verify(authApplicationService).logout(any());
    }

    @Test
    void anonymousToken_shouldReturnAccessToken() throws Exception {
        when(authApplicationService.issueAnonymousToken()).thenReturn(new AuthTokenAppDto("anonymous.user",
                "anonymous-session", "anon-token", LocalDateTime.now().plusMinutes(15), null, null));

        TestIo.input("endpoint", "/api/auth/anonymous");
        TestIo.output("userId", "anonymous.user");
        mockMvc.perform(post("/api/auth/anonymous")).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("anonymous.user"))
                .andExpect(jsonPath("$.accessToken").value("anon-token"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist());

        verify(authApplicationService).issueAnonymousToken();
    }

    @Test
    void info_withoutToken_shouldReturnAnonymousGrants() throws Exception {
        when(authApplicationService.getAnonymousAuthenticationInfo()).thenReturn(new AuthenticationInfoAppDto(
                "anonymous.user", "anonymous", "", Set.of("anonymous"), Set.of("anonymous.permission"),
                Set.of("api.content.public.read", "menu.contents")));

        TestIo.input("authorizationHeader", null);
        TestIo.output("userId", "anonymous.user");
        TestIo.output("resourceIds", "[api.content.public.read, menu.contents]");
        mockMvc.perform(get("/api/auth/info")).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("anonymous.user"))
                .andExpect(jsonPath("$.roleIds[0]").value("anonymous"))
                .andExpect(jsonPath("$.resourceIds.length()").value(2));

        verify(authApplicationService).getAnonymousAuthenticationInfo();
    }

    @Test
    void logoutAll_shouldReturn204() throws Exception {
        AccessToken payload = new AccessToken("user-1", "session-1", "testuser", LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().plusMinutes(25));
        when(tokenCodec.decode(anyString())).thenReturn(payload);

        TestIo.input("accessToken", "test-access-token");
        TestIo.output("status", 204);
        mockMvc.perform(post("/api/auth/logout-all").header("Authorization", "Bearer test-access-token"))
                .andExpect(status().isNoContent());

        verify(authApplicationService).logoutAll(any());
    }

}
