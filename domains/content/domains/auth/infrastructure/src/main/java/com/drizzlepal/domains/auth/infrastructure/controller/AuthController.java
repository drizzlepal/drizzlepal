package com.drizzlepal.domains.auth.infrastructure.controller;

import java.util.List;

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.command.LoginCommand;
import com.drizzlepal.domains.auth.application.service.command.LogoutAllCommand;
import com.drizzlepal.domains.auth.application.service.command.LogoutCommand;
import com.drizzlepal.domains.auth.application.service.command.RefreshAccessTokenCommand;
import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthTokenResult;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.AuthInfoResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.AuthTokenResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.LoginRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.RefreshTokenRequest;
import com.drizzlepal.commons.logging.LogUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证管理")
@RestController
@RequestMapping("/api/auth")
public class AuthController extends AbstractInfrastructureController {

    private final AuthApplicationService authApplicationService;

    private final TokenCodec tokenCodec;

    public AuthController(AuthApplicationService authApplicationService, TokenCodec tokenCodec) {
        this.authApplicationService = authApplicationService;
        this.tokenCodec = tokenCodec;
    }

    /**
     * 用户登录。
     *
     * @param request
     *        登录请求
     * @param servletRequest
     *        Servlet 请求
     * @return 认证令牌响应
     */
    @Operation(summary = "用户登录")
    @AuditLog(module = "auth", action = "login", targetType = "auth")
    @PostMapping("/login")
    public ResponseEntity<AuthTokenResponse> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest) {
        LogUtils.interfaceLog("接口调用 POST /api/auth/login identifier={} clientIp={}", request.getIdentifier(),
                servletRequest.getRemoteAddr());
        AuthTokenResult result = authApplicationService
                .login(new LoginCommand(request.getIdentifier(), request.getPassword(), request.getDeviceType(),
                        request.getDeviceId(), servletRequest.getRemoteAddr(), servletRequest.getHeader("User-Agent")));
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 获取当前用户认证信息。
     *
     * @param servletRequest
     *        Servlet 请求
     * @return 用户认证信息响应
     */
    @Operation(summary = "获取当前用户认证信息", description = "从 Authorization header（Bearer token）解析会话并返回角色/权限/资源编码")
    @GetMapping("/info")
    public ResponseEntity<AuthInfoResponse> info(@Parameter(in = ParameterIn.HEADER, name = "Authorization",
            description = "Bearer 访问令牌", required = true) HttpServletRequest servletRequest) {
        String accessToken = extractToken(servletRequest);
        LogUtils.interfaceLog("接口调用 GET /api/auth/info");
        AuthenticationInfoResult result = authApplicationService
                .getAuthenticationInfo(new GetAuthenticationInfoCommand(accessToken));
        return ResponseEntity.ok(new AuthInfoResponse(result.getUserId(), result.getUsername(), result.getSessionId(),
                List.copyOf(result.getRoleIds()), List.copyOf(result.getPermissionIds()),
                List.copyOf(result.getResourceIds())));
    }

    /**
     * 刷新访问令牌。
     *
     * @param request
     *        刷新令牌请求
     * @return 认证令牌响应
     */
    @Operation(summary = "刷新访问令牌")
    @AuditLog(module = "auth", action = "refresh", targetType = "auth")
    @PostMapping("/refresh")
    public ResponseEntity<AuthTokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/auth/refresh");
        AuthTokenResult result = authApplicationService
                .refresh(new RefreshAccessTokenCommand(request.getRefreshToken()));
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 登出。
     *
     * @param servletRequest
     *        Servlet 请求
     * @return 无内容响应
     */
    @Operation(summary = "登出", description = "从 Authorization header（Bearer token）中解析 session 并吊销")
    @AuditLog(module = "auth", action = "logout", targetType = "auth")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Parameter(in = ParameterIn.HEADER, name = "Authorization",
            description = "Bearer 访问令牌", required = true) HttpServletRequest servletRequest) {
        String accessToken = extractToken(servletRequest);
        AccessToken payload = tokenCodec.decode(accessToken);
        LogUtils.interfaceLog("接口调用 POST /api/auth/logout sessionId={}", payload.getSessionId());
        authApplicationService.logout(new LogoutCommand(payload.getSessionId()));
        return ResponseEntity.noContent().build();
    }

    /**
     * 全员登出。
     *
     * @param servletRequest
     *        Servlet 请求
     * @return 无内容响应
     */
    @Operation(summary = "全员登出", description = "吊销该用户所有 session")
    @AuditLog(module = "auth", action = "logoutAll", targetType = "auth")
    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(@Parameter(in = ParameterIn.HEADER, name = "Authorization",
            description = "Bearer 访问令牌", required = true) HttpServletRequest servletRequest) {
        String accessToken = extractToken(servletRequest);
        AccessToken payload = tokenCodec.decode(accessToken);
        LogUtils.interfaceLog("接口调用 POST /api/auth/logout-all userId={}", payload.getUserId());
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
