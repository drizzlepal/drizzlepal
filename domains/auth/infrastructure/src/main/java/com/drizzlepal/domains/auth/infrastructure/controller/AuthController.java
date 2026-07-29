package com.drizzlepal.domains.auth.infrastructure.controller;

import com.drizzlepal.domains.auth.domain.application.command.LoginCommand;
import com.drizzlepal.domains.auth.domain.application.command.LogoutAllCommand;
import com.drizzlepal.domains.auth.domain.application.command.LogoutCommand;
import com.drizzlepal.domains.auth.domain.application.command.RefreshAccessTokenCommand;
import com.drizzlepal.domains.auth.domain.application.result.AuthTokenResult;
import com.drizzlepal.domains.auth.domain.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.domain.model.AccessTokenPayload;
import com.drizzlepal.domains.auth.domain.port.AccessTokenCodec;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.AuthTokenResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.LoginRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.RefreshTokenRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证管理")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthApplicationService authApplicationService;

    private final AccessTokenCodec accessTokenCodec;

    public AuthController(AuthApplicationService authApplicationService, AccessTokenCodec accessTokenCodec) {
        this.authApplicationService = authApplicationService;
        this.accessTokenCodec = accessTokenCodec;
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public ResponseEntity<AuthTokenResponse> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest) {
        AuthTokenResult result = authApplicationService
                .login(new LoginCommand(request.getUsername(), request.getPassword(), request.getDeviceType(),
                        request.getDeviceId(), servletRequest.getRemoteAddr(),
                        servletRequest.getHeader("User-Agent")));
        return ResponseEntity.ok(toResponse(result));
    }

    @Operation(summary = "刷新访问令牌")
    @PostMapping("/refresh")
    public ResponseEntity<AuthTokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthTokenResult result = authApplicationService
                .refresh(new RefreshAccessTokenCommand(request.getRefreshToken()));
        return ResponseEntity.ok(toResponse(result));
    }

    @Operation(summary = "登出", description = "从 Authorization header（Bearer token）中解析 session 并吊销")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Parameter(in = ParameterIn.HEADER, name = "Authorization",
                    description = "Bearer 访问令牌", required = true)
            HttpServletRequest servletRequest) {
        String accessToken = extractToken(servletRequest);
        AccessTokenPayload payload = accessTokenCodec.decode(accessToken);
        authApplicationService.logout(new LogoutCommand(payload.getSessionId()));
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "全员登出", description = "吊销该用户所有 session")
    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(
            @Parameter(in = ParameterIn.HEADER, name = "Authorization",
                    description = "Bearer 访问令牌", required = true)
            HttpServletRequest servletRequest) {
        String accessToken = extractToken(servletRequest);
        AccessTokenPayload payload = accessTokenCodec.decode(accessToken);
        authApplicationService.logoutAll(new LogoutAllCommand(payload.getUserId()));
        return ResponseEntity.noContent().build();
    }

    private static String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        throw new IllegalArgumentException("Missing or invalid Authorization header");
    }

    private static AuthTokenResponse toResponse(AuthTokenResult result) {
        return new AuthTokenResponse(result.getUserId(), result.getSessionId(), result.getAccessToken(),
                result.getAccessTokenExpiresAt(), result.getRefreshToken(), result.getRefreshTokenExpiresAt());
    }

}
