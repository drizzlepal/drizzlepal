package com.drizzlepal.domains.auth.infrastructure.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.domains.auth.application.model.AccessTokenPayload;
import com.drizzlepal.domains.auth.application.port.AccessTokenCodec;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.result.AuthTokenResult;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthApplicationService authApplicationService;

    @MockitoBean
    private AccessTokenCodec accessTokenCodec;

    @Test
    void login_shouldReturn200() throws Exception {
        AuthTokenResult result = new AuthTokenResult("user-1", "session-1", "access-token",
                LocalDateTime.now().plusMinutes(30), "refresh-token", LocalDateTime.now().plusDays(30));
        when(authApplicationService.login(any())).thenReturn(result);

        String body = objectMapper.writeValueAsString(Map.of("username", "testuser", "password", "pass123"));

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
        AuthTokenResult result = new AuthTokenResult("user-1", "session-1", "new-access-token",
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
        AccessTokenPayload payload = new AccessTokenPayload("user-1", "session-1", "testuser",
                LocalDateTime.now().minusMinutes(5), LocalDateTime.now().plusMinutes(25));
        when(accessTokenCodec.decode(anyString())).thenReturn(payload);

        TestIo.input("accessToken", "test-access-token");
        TestIo.output("status", 204);
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer test-access-token"))
                .andExpect(status().isNoContent());

        verify(authApplicationService).logout(any());
    }

    @Test
    void logoutAll_shouldReturn204() throws Exception {
        AccessTokenPayload payload = new AccessTokenPayload("user-1", "session-1", "testuser",
                LocalDateTime.now().minusMinutes(5), LocalDateTime.now().plusMinutes(25));
        when(accessTokenCodec.decode(anyString())).thenReturn(payload);

        TestIo.input("accessToken", "test-access-token");
        TestIo.output("status", 204);
        mockMvc.perform(post("/api/auth/logout-all").header("Authorization", "Bearer test-access-token"))
                .andExpect(status().isNoContent());

        verify(authApplicationService).logoutAll(any());
    }

}
