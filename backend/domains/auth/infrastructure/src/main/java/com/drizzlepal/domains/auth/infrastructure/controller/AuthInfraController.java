package com.drizzlepal.domains.auth.infrastructure.controller;

import java.util.List;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.commons.security.crypto.HybridCryptoService;
import com.drizzlepal.domains.auth.application.service.AuthAppService;
import com.drizzlepal.domains.auth.application.dto.LoginAppDto;
import com.drizzlepal.domains.auth.application.dto.LogoutAllAppDto;
import com.drizzlepal.domains.auth.application.dto.LogoutAppDto;
import com.drizzlepal.domains.auth.application.dto.RefreshAccessTokenAppDto;
import com.drizzlepal.domains.auth.application.dto.AuthTokenAppDto;
import com.drizzlepal.domains.auth.application.dto.AuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.GetAuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.infrastructure.controller.request.LoginInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.RefreshTokenInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.response.AuthInfoInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.AuthTokenInfraResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.annotation.TraceLog;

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
public class AuthInfraController implements InfrastructureController {

    /** 认证应用服务。 */
    private final AuthAppService authApplicationService;

    /** JWT 令牌编解码器。 */
    private final TokenCodec tokenCodec;

    /** 加密服务（用于解密前端加密的密码）。 */
    private final HybridCryptoService cryptoService;

    /** 构造AuthInfraController。 */
    public AuthInfraController(AuthAppService authApplicationService, TokenCodec tokenCodec,
            HybridCryptoService cryptoService) {
        this.authApplicationService = authApplicationService;
        this.tokenCodec = tokenCodec;
        this.cryptoService = cryptoService;
    }

    /**
     * 用户登录。
     *
     * @param request        登录请求
     * @param servletRequest Servlet 请求
     * @return 认证令牌响应
     */
    @Operation(summary = "用户登录")
    @TraceLog
    @PostMapping("/login")
    public ResponseEntity<AuthTokenInfraResult> login(@Valid @RequestBody LoginInfraRequest request,
            HttpServletRequest servletRequest) {
        String plainPassword = request.getPlainPassword(cryptoService);
        AuthTokenAppDto result = authApplicationService.login(new LoginAppDto(request.getIdentifier(),
                plainPassword, request.getDeviceType(), request.getDeviceId(),
                LogContext.getRemoteClientIp().orElseGet(() -> "-"), LogContext.getUserAgent().orElseGet(() -> "-")));
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 获取匿名访客令牌：未登录访问者可直接调用，令牌主体为 anonymous.user，
     * 权限按「匿名访客」角色实时解析 —— 给该角色加资源码即刻对游客生效。
     *
     * @return 匿名访客访问令牌（无刷新令牌）
     */
    @Operation(summary = "获取匿名访客令牌", description = "无需登录；返回 anonymous.user 主体的短期访问令牌，权限由匿名访客角色决定")
    @TraceLog
    @PostMapping("/anonymous")
    public ResponseEntity<AuthTokenInfraResult> anonymousToken() {
        return ResponseEntity.ok(toResponse(authApplicationService.issueAnonymousToken()));
    }

    /**
     * 获取当前用户认证信息。
     *
     * @param servletRequest Servlet 请求
     * @return 用户认证信息响应
     */
    @Operation(summary = "获取当前用户认证信息", description = "从 Authorization header（Bearer token）解析会话并返回角色/权限/资源编码")
    @TraceLog
    @GetMapping("/info")
    public ResponseEntity<AuthInfoInfraResult> info(@Parameter(in = ParameterIn.HEADER, name = "Authorization",
            description = "Bearer 访问令牌", required = false) HttpServletRequest servletRequest) {
        String accessToken = extractTokenOrNull(servletRequest);

        // 无令牌 = 匿名访客：按「匿名访客」角色解析资源码，前端据此渲染菜单，
        // 后端接口也按同一份资源码鉴权 —— 给该角色加权限即时对访客生效。
        AuthenticationInfoAppDto result = accessToken == null
                ? authApplicationService.getAnonymousAuthenticationInfo()
                : authApplicationService.getAuthenticationInfo(new GetAuthenticationInfoAppDto(accessToken));
        return ResponseEntity.ok(new AuthInfoInfraResult(result.getUserId(), result.getUsername(),
                result.getSessionId(), List.copyOf(result.getRoleIds()), List.copyOf(result.getPermissionIds()),
                List.copyOf(result.getResourceIds())));
    }

    /**
     * 刷新访问令牌。
     *
     * @param request 刷新令牌请求
     * @return 认证令牌响应
     */
    @Operation(summary = "刷新访问令牌")
    @TraceLog
    @PostMapping("/refresh")
    public ResponseEntity<AuthTokenInfraResult> refresh(@Valid @RequestBody RefreshTokenInfraRequest request) {

        AuthTokenAppDto result = authApplicationService
                .refresh(new RefreshAccessTokenAppDto(request.getRefreshToken()));
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 登出。
     *
     * @param servletRequest Servlet 请求
     * @return 无内容响应
     */
    @Operation(summary = "登出", description = "从 Authorization header（Bearer token）中解析 session 并吊销")
    @TraceLog
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Parameter(in = ParameterIn.HEADER, name = "Authorization",
            description = "Bearer 访问令牌", required = true) HttpServletRequest servletRequest) {
        String accessToken = extractToken(servletRequest);
        AccessToken payload = tokenCodec.decode(accessToken);

        authApplicationService.logout(new LogoutAppDto(payload.getSessionId()));
        return ResponseEntity.noContent().build();
    }

    /**
     * 全员登出。
     *
     * @param servletRequest Servlet 请求
     * @return 无内容响应
     */
    @Operation(summary = "全员登出", description = "吊销该用户所有 session")
    @TraceLog
    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(@Parameter(in = ParameterIn.HEADER, name = "Authorization",
            description = "Bearer 访问令牌", required = true) HttpServletRequest servletRequest) {
        String accessToken = extractToken(servletRequest);
        AccessToken payload = tokenCodec.decode(accessToken);

        authApplicationService.logoutAll(new LogoutAllAppDto(payload.getUserId()));
        return ResponseEntity.noContent().build();
    }

    /**
     * 解析 Authorization 头中的访问令牌；缺失或不合法时返回 {@code null}（匿名访客）。
     *
     * @param request Servlet 请求
     * @return 访问令牌；无令牌返回 null
     */
    private static String extractTokenOrNull(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ") && header.length() > 7) {
            return header.substring(7);
        }
        return null;
    }

    private static String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        throw new IllegalArgumentException("Missing or invalid Authorization header");
    }

    private static AuthTokenInfraResult toResponse(AuthTokenAppDto result) {
        return new AuthTokenInfraResult(result.getUserId(), result.getSessionId(), result.getAccessToken(),
                result.getAccessTokenExpiresAt(), result.getRefreshToken(), result.getRefreshTokenExpiresAt());
    }

}
