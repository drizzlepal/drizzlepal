package com.drizzlepal.domains.auth.infrastructure.controller;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.dto.ProfileAppDto;
import com.drizzlepal.domains.auth.application.dto.SessionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateProfileAppDto;
import com.drizzlepal.domains.auth.application.service.ProfileAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.request.ChangePasswordInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.UpdateProfileInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.response.ProfileInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.SessionInfraResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.commons.logging.annotation.TraceLog;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 个人中心控制器：当前登录用户自助资料/安全/会话管理。
 *
 * <p>
 * 所有接口仅要求有效访问令牌（无需功能权限点），身份从令牌解析，不信任请求参数。
 * </p>
 */
@Tag(name = "个人中心")
@RestController
@RequestMapping("/api/auth/me")
public class ProfileInfraController implements InfrastructureController {

    /** DTO 时间转 ISO 字符串格式。 */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    /** 个人中心应用服务。 */
    private final ProfileAppService profileAppService;

    /** JWT 令牌编解码器（解析当前用户/会话 ID）。 */
    private final TokenCodec tokenCodec;

    /**
     * 构造个人中心控制器。
     *
     * @param profileAppService 个人中心应用服务
     * @param tokenCodec        JWT 令牌编解码器
     */
    public ProfileInfraController(ProfileAppService profileAppService, TokenCodec tokenCodec) {
        this.profileAppService = profileAppService;
        this.tokenCodec = tokenCodec;
    }

    /**
     * 查询当前用户个人资料。
     *
     * @param servletRequest Servlet 请求
     * @return 个人资料
     */
    @Operation(summary = "查询个人资料", description = "返回当前登录用户的昵称/邮箱/手机号/头像/简介等")
    @TraceLog
    @GetMapping
    public ResponseEntity<ProfileInfraResult> getProfile(HttpServletRequest servletRequest) {
        String userId = requireUserId(servletRequest);
        return ResponseEntity.ok(toResult(profileAppService.getProfile(userId)));
    }

    /**
     * 更新个人资料。
     *
     * @param request        资料更新请求
     * @param servletRequest Servlet 请求
     * @return 更新后的个人资料
     */
    @Operation(summary = "更新个人资料", description = "更新昵称/邮箱/手机号/简介；用户名不可修改")
    @TraceLog
    @PutMapping
    public ResponseEntity<ProfileInfraResult> updateProfile(@Valid @RequestBody UpdateProfileInfraRequest request,
            HttpServletRequest servletRequest) {
        String userId = requireUserId(servletRequest);
        ProfileAppDto result = profileAppService.updateProfile(userId,
                new UpdateProfileAppDto(request.getNickname(), request.getEmail(), request.getMobile(),
                        request.getBio()));
        return ResponseEntity.ok(toResult(result));
    }

    /**
     * 修改密码。
     *
     * @param request        改密请求
     * @param servletRequest Servlet 请求
     * @return 204
     */
    @Operation(summary = "修改密码", description = "校验旧密码后更新；其他设备的会话将被吊销，需重新登录")
    @TraceLog
    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordInfraRequest request,
            HttpServletRequest servletRequest) {
        AccessToken payload = decode(servletRequest);
        profileAppService.changePassword(payload.getUserId(), payload.getSessionId(), request.getOldPassword(),
                request.getNewPassword());
        return ResponseEntity.noContent().build();
    }

    /**
     * 列出当前用户活跃会话。
     *
     * @param servletRequest Servlet 请求
     * @return 会话列表
     */
    @Operation(summary = "查询活跃会话", description = "列出当前用户全部活跃登录会话，并标记当前会话")
    @TraceLog
    @GetMapping("/sessions")
    public ResponseEntity<List<SessionInfraResult>> listSessions(HttpServletRequest servletRequest) {
        AccessToken payload = decode(servletRequest);
        List<SessionAppDto> sessions = profileAppService.listSessions(payload.getUserId(), payload.getSessionId());
        return ResponseEntity
                .ok(sessions.stream().map(ProfileInfraController::toSessionResult).toList());
    }

    /**
     * 吊销指定会话（踢出其他设备）。
     *
     * @param sessionId      待吊销会话 ID
     * @param servletRequest Servlet 请求
     * @return 204
     */
    @Operation(summary = "吊销会话", description = "踢出指定登录会话；不能吊销当前会话（用退出登录）")
    @TraceLog
    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<Void> revokeSession(@PathVariable("sessionId") String sessionId,
            HttpServletRequest servletRequest) {
        AccessToken payload = decode(servletRequest);
        profileAppService.revokeSession(payload.getUserId(), payload.getSessionId(), sessionId);
        return ResponseEntity.noContent().build();
    }

    /**
     * 上传头像。
     *
     * @param file           头像文件（JPG/PNG/WEBP/GIF，≤2MB）
     * @param servletRequest Servlet 请求
     * @return 更新后的个人资料
     */
    @Operation(summary = "上传头像", description = "multipart 上传头像到对象存储并更新头像 URL；仅图片，≤2MB")
    @TraceLog
    @PutMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProfileInfraResult> updateAvatar(
            @RequestPart("file") MultipartFile file, HttpServletRequest servletRequest) {
        String userId = requireUserId(servletRequest);
        try (InputStream content = file.getInputStream()) {
            ProfileAppDto result = profileAppService.updateAvatar(userId, file.getOriginalFilename(),
                    file.getContentType(), content, file.getSize());
            return ResponseEntity.ok(toResult(result));
        } catch (IOException e) {
            throw new IllegalStateException("读取头像上传流失败", e);
        }
    }

    /** 解析当前用户 ID（令牌缺失/无效时由令牌解析链路统一处理）。 */
    private String requireUserId(HttpServletRequest servletRequest) {
        return decode(servletRequest).getUserId();
    }

    /** 从 Authorization 头解析并解码令牌。 */
    private AccessToken decode(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Missing or invalid Authorization header");
        }
        return tokenCodec.decode(token);
    }

    /** 应用 DTO 转响应。 */
    private static ProfileInfraResult toResult(ProfileAppDto dto) {
        return new ProfileInfraResult(dto.getUserId(), dto.getUsername(), dto.getNickname(), dto.getEmail(),
                dto.getMobile(), dto.getAvatarUrl(), dto.getBio(), format(dto.getCreatedAt()));
    }

    /** 会话 DTO 转响应。 */
    private static SessionInfraResult toSessionResult(SessionAppDto dto) {
        return new SessionInfraResult(dto.getSessionId(), dto.getDeviceType(), dto.getDeviceId(), dto.getClientIp(),
                dto.getUserAgent(), dto.isCurrent(), dto.getIssuedAt(), dto.getLastAccessAt(), dto.getExpiresAt());
    }

    /** 时间格式化（null 安全）。 */
    private static String format(LocalDateTime time) {
        return time == null ? null : TIME_FORMATTER.format(time);
    }

}
