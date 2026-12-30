package com.drizzlepal.domains.auth.application.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.AnonymousPrincipal;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.model.AuthTokenPolicyAppModel;
import com.drizzlepal.domains.auth.application.port.LoginIpPolicyAppPort;
import com.drizzlepal.domains.auth.application.port.RefreshTokenGeneratorAppPort;
import com.drizzlepal.domains.auth.application.port.RefreshTokenHasherAppPort;
import com.drizzlepal.domains.auth.application.dto.AuthTokenAppDto;
import com.drizzlepal.domains.auth.application.dto.AuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.GetAuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.LoginAppDto;
import com.drizzlepal.domains.auth.application.dto.LogoutAllAppDto;
import com.drizzlepal.domains.auth.application.dto.LogoutAppDto;
import com.drizzlepal.domains.auth.application.dto.RefreshAccessTokenAppDto;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.domain.exception.AccountLockedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.InactiveUserExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.InvalidSessionExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.LoginIpNotAllowedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.IdentifierGeneratorDomainPort;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;

public class AuthAppServiceImpl implements AuthAppService {

    /**
     * 会话TTL系统设置编码
     */
    private static final String CODE_SESSION_TTL = "auth.security.sessionTtl";

    /**
     * 最大登录尝试次数系统设置编码
     */
    private static final String CODE_MAX_LOGIN_ATTEMPTS = "auth.security.maxLoginAttempts";

    /** 系统设置项：登录 IP 白名单（全局）；同名键在用户级设置中存在时对该用户单独生效。 */
    private static final String CODE_LOGIN_IP_WHITELIST = "auth.security.loginIpWhitelist";

    /**
     * 账号锁定分钟数系统设置编码
     */
    private static final String CODE_LOCKOUT_MINUTES = "auth.security.lockoutMinutes";

    /**
     * 默认最大登录尝试次数
     */
    private static final long DEFAULT_MAX_LOGIN_ATTEMPTS = 5L;

    /**
     * 默认账号锁定分钟数
     */
    private static final long DEFAULT_LOCKOUT_MINUTES = 30L;

    /**
     * 用户仓储
     */
    private final UserRepositoryDomainRepository userRepository;

    /**
     * 会话仓储
     */
    private final SessionRepositoryDomainRepository sessionRepository;

    /**
     * 刷新令牌仓储
     */
    private final RefreshTokenRepositoryDomainRepository refreshTokenRepository;

    /**
     * 认证查询仓储
     */
    private final AuthQueryRepositoryDomainRepository authQueryRepository;

    /**
     * 密码编码器
     */
    private final PasswordEncoderDomainPort passwordEncoder;

    /**
     * 标识生成器
     */
    private final IdentifierGeneratorDomainPort identifierGenerator;

    /**
     * 刷新令牌生成器
     */
    private final RefreshTokenGeneratorAppPort refreshTokenGenerator;

    /**
     * 刷新令牌哈希器
     */
    private final RefreshTokenHasherAppPort refreshTokenHasher;

    /**
     * 令牌编解码器
     */
    private final TokenCodec tokenCodec;

    /**
     * 令牌策略
     */
    private final AuthTokenPolicyAppModel authTokenPolicy;

    /**
     * 认证领域服务
     */
    private final AuthDomainAppService authDomainService;

    /**
     * 设置值服务
     */
    private final SettingValueAppService settingValueService;

    /**
     * 登录 IP 准入策略（未配置白名单时放行所有 IP）
     */
    private final LoginIpPolicyAppPort loginIpPolicy;

    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /**
     * 构造认证应用服务。
     *
     * @param userRepository         用户仓储
     * @param sessionRepository      会话仓储
     * @param refreshTokenRepository 刷新令牌仓储
     * @param authQueryRepository    认证查询仓储
     * @param passwordEncoder        密码编码器
     * @param identifierGenerator    标识生成器
     * @param refreshTokenGenerator  刷新令牌生成器
     * @param refreshTokenHasher     刷新令牌哈希器
     * @param tokenCodec             令牌编解码器
     * @param authTokenPolicy        令牌策略
     * @param authDomainService      认证领域服务
     * @param settingValueService    设置值服务
     * @param domainLogger           领域日志
     */
    public AuthAppServiceImpl(UserRepositoryDomainRepository userRepository,
            SessionRepositoryDomainRepository sessionRepository,
            RefreshTokenRepositoryDomainRepository refreshTokenRepository,
            AuthQueryRepositoryDomainRepository authQueryRepository, PasswordEncoderDomainPort passwordEncoder,
            IdentifierGeneratorDomainPort identifierGenerator, RefreshTokenGeneratorAppPort refreshTokenGenerator,
            RefreshTokenHasherAppPort refreshTokenHasher, TokenCodec tokenCodec,
            AuthTokenPolicyAppModel authTokenPolicy, AuthDomainAppService authDomainService,
            SettingValueAppService settingValueService, LoginIpPolicyAppPort loginIpPolicy,
            DomainLogger domainLogger) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.authQueryRepository = authQueryRepository;
        this.passwordEncoder = passwordEncoder;
        this.identifierGenerator = identifierGenerator;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.refreshTokenHasher = refreshTokenHasher;
        this.tokenCodec = tokenCodec;
        this.authTokenPolicy = authTokenPolicy;
        this.authDomainService = authDomainService;
        this.settingValueService = settingValueService;
        this.loginIpPolicy = loginIpPolicy;
        this.domainLogger = domainLogger;
    }

    @Override
    public AuthenticationInfoAppDto getAuthenticationInfo(GetAuthenticationInfoAppDto command) {
        AccessToken payload = tokenCodec.decode(command.getAccessToken());
        // 匿名访客令牌没有真实会话与用户状态，直接按「匿名访客」角色解析权限
        if (AnonymousPrincipal.USER_ID.equals(payload.getUserId())) {
            return getAnonymousAuthenticationInfo();
        }
        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(payload.getSessionId());
        UserIdDomainValueObj userId = new UserIdDomainValueObj(payload.getUserId());
        SessionDomainAggregate session = loadSession(sessionId, LocalDateTime.now());
        UserDomainAggregate user = loadUser(userId);
        authDomainService.ensureUserActive(user);
        Set<String> roleIds = mapRoleIds(user);
        Set<String> permissionIds = mapPermissionIds(userId);
        Set<String> resourceIds = mapResourceIds(userId);
        domainLogger.info("获取认证信息 userId={} sessionId={}", user.getId().getValue(), session.getId().getValue());
        return new AuthenticationInfoAppDto(user.getId().getValue(), user.getUsername(), session.getId().getValue(),
                roleIds, permissionIds, resourceIds);
    }

    @Override
    public AuthTokenAppDto issueAnonymousToken() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plus(authTokenPolicy.getAccessTokenTtl());
        AccessToken payload = new AccessToken(AnonymousPrincipal.USER_ID, AnonymousPrincipal.SESSION_ID,
                AnonymousPrincipal.USERNAME, now, expiresAt);
        String accessToken = tokenCodec.issue(payload);
        domainLogger.info("签发匿名访客令牌 expiresAt={}", expiresAt);
        return new AuthTokenAppDto(AnonymousPrincipal.USER_ID, AnonymousPrincipal.SESSION_ID, accessToken, expiresAt,
                null, null);
    }

    @Override
    public AuthenticationInfoAppDto getAnonymousAuthenticationInfo() {
        UserIdDomainValueObj userId = new UserIdDomainValueObj(AnonymousPrincipal.USER_ID);
        Set<String> roleIds = new LinkedHashSet<>();
        for (RoleIdDomainValueObj roleId : authQueryRepository.findRoleIdsByUserId(userId)) {
            roleIds.add(roleId.getValue());
        }
        Set<String> permissionIds = mapPermissionIds(userId);
        Set<String> resourceIds = mapResourceIds(userId);
        domainLogger.info("获取匿名访客认证信息 roles={} permissions={} resources={}", roleIds.size(),
                permissionIds.size(), resourceIds.size());
        return new AuthenticationInfoAppDto(AnonymousPrincipal.USER_ID, AnonymousPrincipal.USERNAME, "", roleIds,
                permissionIds, resourceIds);
    }

    @Override
    public AuthTokenAppDto login(LoginAppDto command) {
        long start = System.currentTimeMillis();
        ensureLoginIpAllowed(command);
        LocalDateTime now = LocalDateTime.now();
        int maxLoginAttempts = (int) readLongSystemSetting(CODE_MAX_LOGIN_ATTEMPTS, DEFAULT_MAX_LOGIN_ATTEMPTS);
        Duration lockoutDuration = Duration
                .ofMinutes(readLongSystemSetting(CODE_LOCKOUT_MINUTES, DEFAULT_LOCKOUT_MINUTES));
        Optional<UserDomainAggregate> candidate = userRepository.findByUsernameOrId(command.getIdentifier());
        UserDomainAggregate user;
        try {
            user = authDomainService.authenticate(candidate, command.getPassword(), passwordEncoder, maxLoginAttempts,
                    lockoutDuration, now, command.getIdentifier(), command.getClientIp());
        } catch (AccountLockedExceptionDomainException e) {
            candidate.ifPresent(userRepository::save);
            throw e;
        } catch (AuthenticationFailedExceptionDomainException e) {
            candidate.ifPresent(userRepository::save);
            throw e;
        } catch (InactiveUserExceptionDomainException e) {
            candidate.ifPresent(userRepository::save);
            domainLogger.auditEvent(DomainLogger.EVENT_LOGIN_FAIL,
                    buildLoginAuditPayload(command.getIdentifier(), command.getClientIp(), "用户状态不可登录"));
            throw e;
        }
        userRepository.save(user);
        ensureUserLoginIpAllowed(command, user);
        SessionDomainAggregate session = buildSession(user, command, now, resolveSessionTtl());
        String rawRefreshToken = refreshTokenGenerator.generate();
        RefreshTokenDomainAggregate refreshToken = buildRefreshToken(session.getId(), rawRefreshToken, null, now,
                session.getExpiresAt());
        sessionRepository.save(session);
        refreshTokenRepository.save(refreshToken);
        domainLogger.auditEvent(DomainLogger.EVENT_LOGIN_SUCCESS, buildLoginSuccessAuditPayload(command, user,
                session));
        domainLogger.trace(start, "登录成功",
                Map.of("userId", user.getId().getValue(), "sessionId", session.getId().getValue(), "username",
                        user.getUsername(), "deviceType", command.getDeviceType(), "clientIp", command.getClientIp()));
        return buildTokenResult(user, session, rawRefreshToken, refreshToken.getExpiresAt(), now);
    }

    /**
     * 登录 IP 准入校验：白名单未配置时直接放行。
     *
     * <p>
     * 在用户查找之前就拦截，避免「白名单外的 IP 也能通过错误信息探测账号是否存在」，
     * 同时把拒绝事件写进审计日志，便于安全排查。
     * </p>
     *
     * @param command 登录命令
     * @throws LoginIpNotAllowedExceptionDomainException 客户端 IP 不在白名单内
     */
    private void ensureLoginIpAllowed(LoginAppDto command) {
        String clientIp = command.getClientIp();
        // 第一层：系统设置里的全局白名单（用户管理 › 系统设置维护）
        String systemSpec = readStringSystemSetting(CODE_LOGIN_IP_WHITELIST);
        if (!loginIpPolicy.isAllowed(clientIp, systemSpec)) {
            rejectLoginIp(command, "登录 IP 不在系统白名单内", clientIp);
        }
    }

    /**
     * 用户级登录 IP 白名单校验（第二层）：系统白名单通过后，再看该用户自己是否配置了更严格的列表。
     *
     * <p>
     * 放在密码校验之后执行，避免白名单外的请求通过报错差异探测账号是否存在。
     * </p>
     *
     * @param command 登录命令
     * @param user    已通过密码校验的用户
     */
    private void ensureUserLoginIpAllowed(LoginAppDto command, UserDomainAggregate user) {
        String clientIp = command.getClientIp();
        String userSpec = readUserSetting(CODE_LOGIN_IP_WHITELIST, user.getId().getValue());
        if (!loginIpPolicy.isAllowed(clientIp, userSpec)) {
            rejectLoginIp(command, "登录 IP 不在用户白名单内", clientIp);
        }
    }

    private void rejectLoginIp(LoginAppDto command, String reason, String clientIp) {
        domainLogger.auditEvent(DomainLogger.EVENT_LOGIN_FAIL,
                buildLoginAuditPayload(command.getIdentifier(), clientIp, reason));
        throw new LoginIpNotAllowedExceptionDomainException(reason + ": " + clientIp);
    }

    /**
     * 构造登录失败的结构化审计事件载荷：用 LinkedHashMap 保持键序并兼容可能为空的
     * identifier/clientIp（Map.of 遇 null 值会 NPE），缺失字段由审计侧回退日志上下文。
     *
     * @param identifier 登录标识（用户名/用户编码）
     * @param clientIp   客户端 IP
     * @param reason     失败原因文案
     * @return 载荷映射（identifier/clientIp/reason）
     */
    private Map<String, Object> buildLoginAuditPayload(String identifier, String clientIp, String reason) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(DomainLogger.FIELD_IDENTIFIER, identifier);
        payload.put(DomainLogger.FIELD_CLIENT_IP, clientIp);
        payload.put(DomainLogger.FIELD_REASON, reason);
        return payload;
    }

    /**
     * 构造登录成功的结构化审计事件载荷：携带登录标识、用户、会话与终端上下文，
     * 缺省项由审计侧回退日志上下文。
     *
     * @param command 登录命令
     * @param user    认证成功的用户
     * @param session 新建的会话
     * @return 载荷映射
     */
    private Map<String, Object> buildLoginSuccessAuditPayload(LoginAppDto command, UserDomainAggregate user,
            SessionDomainAggregate session) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(DomainLogger.FIELD_IDENTIFIER, command.getIdentifier());
        payload.put(DomainLogger.FIELD_USER_ID, user.getId().getValue());
        payload.put(DomainLogger.FIELD_USERNAME, user.getUsername());
        payload.put(DomainLogger.FIELD_SESSION_ID, session.getId().getValue());
        payload.put(DomainLogger.FIELD_TERMINAL, command.getDeviceType());
        if (command.getDeviceId() != null) {
            payload.put(DomainLogger.FIELD_DEVICE_ID, command.getDeviceId());
        }
        payload.put(DomainLogger.FIELD_CLIENT_IP, command.getClientIp());
        if (command.getUserAgent() != null) {
            payload.put(DomainLogger.FIELD_USER_AGENT, command.getUserAgent());
        }
        return payload;
    }

    @Override
    public AuthTokenAppDto refresh(RefreshAccessTokenAppDto command) {
        return doRefresh(command);
    }

    private AuthTokenAppDto doRefresh(RefreshAccessTokenAppDto command) {
        long start = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();
        try {
            RefreshTokenDomainAggregate refreshToken = loadRefreshToken(command.getRefreshToken(), now);
            SessionDomainAggregate session = loadSession(refreshToken.getSessionId(), now);
            UserDomainAggregate user = loadUser(session.getUserId());
            authDomainService.ensureUserActive(user);
            // 若令牌处于撤销宽限期内，标记已使用宽限，防止重复利用
            if (refreshToken.getRevokedAt() != null && refreshToken.isInGracePeriod(now)) {
                refreshToken.markUsedInGracePeriod();
                refreshTokenRepository.save(refreshToken);
            }
            refreshTokenRepository.revokeById(refreshToken.getId());
            SessionDomainAggregate updatedSession = touchSession(session, now);
            sessionRepository.save(updatedSession);
            String nextRawRefreshToken = refreshTokenGenerator.generate();
            RefreshTokenDomainAggregate nextRefreshToken = buildRefreshToken(session.getId(), nextRawRefreshToken,
                    refreshToken.getId(), now, updatedSession.getExpiresAt());
            refreshTokenRepository.save(nextRefreshToken);
            domainLogger.trace(start, "刷新令牌成功",
                    Map.of("userId", user.getId().getValue(), "sessionId", updatedSession.getId().getValue()));
            return buildTokenResult(user, updatedSession, nextRawRefreshToken, nextRefreshToken.getExpiresAt(), now);
        } catch (InvalidRefreshTokenExceptionDomainException | InvalidSessionExceptionDomainException
                | AuthenticationFailedExceptionDomainException | InactiveUserExceptionDomainException exception) {
            // 刷新被拒（令牌无效/过期/吊销、会话失效、账号停用）计入认证审计事件；
            // 基础设施故障不在此列，避免误标
            domainLogger.auditEvent(DomainLogger.EVENT_REFRESH_REJECT, refreshRejectAuditPayload(exception));
            throw exception;
        }
    }

    /**
     * 构造刷新被拒的结构化审计事件载荷：仅携带原因文案（此时令牌不可信，
     * 不回填任何由刷新令牌派生的用户/会话信息）。
     *
     * @param exception 刷新被拒异常
     * @return 载荷映射
     */
    private static Map<String, Object> refreshRejectAuditPayload(RuntimeException exception) {
        Map<String, Object> payload = new LinkedHashMap<>();
        String message = exception.getMessage();
        payload.put(DomainLogger.FIELD_REASON,
                message == null || message.isBlank() ? "刷新令牌被拒" : "刷新令牌被拒：" + message);
        return payload;
    }

    @Override
    public void logout(LogoutAppDto command) {
        long start = System.currentTimeMillis();
        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(command.getSessionId());
        sessionRepository.revokeById(sessionId);
        refreshTokenRepository.revokeBySessionId(sessionId);
        domainLogger.auditEvent(DomainLogger.EVENT_LOGOUT,
                Map.of(DomainLogger.FIELD_SESSION_ID, sessionId.getValue(), DomainLogger.FIELD_REASON, "退出登录"));
        domainLogger.trace(start, "退出登录", Map.of("sessionId", sessionId.getValue()));
    }

    @Override
    public void logoutAll(LogoutAllAppDto command) {
        long start = System.currentTimeMillis();
        UserIdDomainValueObj userId = new UserIdDomainValueObj(command.getUserId());
        for (SessionDomainAggregate session : sessionRepository.findActiveByUserId(userId)) {
            refreshTokenRepository.revokeBySessionId(session.getId());
        }
        sessionRepository.revokeByUserId(userId);
        domainLogger.auditEvent(DomainLogger.EVENT_LOGOUT_ALL,
                Map.of(DomainLogger.FIELD_USER_ID, userId.getValue(), DomainLogger.FIELD_REASON, "退出全部登录"));
        domainLogger.trace(start, "退出全部登录", Map.of("userId", userId.getValue()));
    }

    private SessionDomainAggregate buildSession(UserDomainAggregate user, LoginAppDto command, LocalDateTime now,
            Duration sessionTtl) {
        LocalDateTime expiresAt = now.plus(sessionTtl);
        return new SessionDomainAggregate(new SessionIdDomainValueObj(identifierGenerator.generate()), user.getId(),
                command.getDeviceType(), command.getDeviceId(), command.getClientIp(), command.getUserAgent(),
                SessionStatusDomainValueObj.ACTIVE, now, now, expiresAt, null);
    }

    private RefreshTokenDomainAggregate buildRefreshToken(SessionIdDomainValueObj sessionId, String rawRefreshToken,
            RefreshTokenIdDomainValueObj rotatedFromId, LocalDateTime now, LocalDateTime sessionExpiresAt) {
        LocalDateTime expiresAt = cap(now.plus(authTokenPolicy.getRefreshTokenTtl()), sessionExpiresAt);
        return new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj(identifierGenerator.generate()),
                sessionId, refreshTokenHasher.hash(rawRefreshToken), expiresAt, rotatedFromId,
                null, null, false);
    }

    private AuthTokenAppDto buildTokenResult(UserDomainAggregate user, SessionDomainAggregate session,
            String rawRefreshToken, LocalDateTime refreshTokenExpiresAt, LocalDateTime now) {
        LocalDateTime accessTokenExpiresAt = cap(now.plus(authTokenPolicy.getAccessTokenTtl()), session.getExpiresAt());
        AccessToken payload = new AccessToken(user.getId().getValue(), session.getId().getValue(), user.getUsername(),
                now, accessTokenExpiresAt);
        String accessToken = tokenCodec.issue(payload);
        return new AuthTokenAppDto(user.getId().getValue(), session.getId().getValue(), accessToken,
                accessTokenExpiresAt, rawRefreshToken, refreshTokenExpiresAt);
    }

    /**
     * 将到期时间限制在会话到期时间内：任何令牌都不得比会话存活更久，保证 系统设置 {@code auth.security.sessionTtl}
     * 作为整体会话时长的语义有效。
     */
    private LocalDateTime cap(LocalDateTime expiresAt, LocalDateTime sessionExpiresAt) {
        return expiresAt.isAfter(sessionExpiresAt) ? sessionExpiresAt : expiresAt;
    }

    private RefreshTokenDomainAggregate loadRefreshToken(String rawRefreshToken, LocalDateTime now) {
        String tokenHash = refreshTokenHasher.hash(rawRefreshToken);
        // 查找包含已撤销但仍在宽限期内的令牌，以支持刷新令牌轮转的并发宽限
        RefreshTokenDomainAggregate refreshToken = refreshTokenRepository.findByTokenHashIncludeRevoked(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenExceptionDomainException("刷新令牌不存在"));
        refreshToken.ensureRefreshTokenValid(now);
        return refreshToken;
    }

    private SessionDomainAggregate loadSession(SessionIdDomainValueObj sessionId, LocalDateTime now) {
        SessionDomainAggregate session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new InvalidSessionExceptionDomainException("会话不存在"));
        session.ensureSessionValid(now);
        return session;
    }

    private UserDomainAggregate loadUser(UserIdDomainValueObj userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AuthenticationFailedExceptionDomainException("用户不存在"));
    }

    private SessionDomainAggregate touchSession(SessionDomainAggregate session, LocalDateTime now) {
        return new SessionDomainAggregate(session.getId(), session.getUserId(), session.getDeviceType(),
                session.getDeviceId(), session.getClientIp(), session.getUserAgent(), session.getStatus(),
                session.getIssuedAt(), now, session.getExpiresAt(), session.getRevokedAt());
    }

    private Set<String> mapRoleIds(UserDomainAggregate user) {
        Set<String> roleIds = new LinkedHashSet<>();
        for (RoleIdDomainValueObj roleId : user.getRoleIds()) {
            roleIds.add(roleId.getValue());
        }
        return roleIds;
    }

    private Set<String> mapPermissionIds(UserIdDomainValueObj userId) {
        Set<String> permissionIds = new LinkedHashSet<>();
        for (PermissionIdDomainValueObj permissionId : authQueryRepository.findPermissionIdsByUserId(userId)) {
            permissionIds.add(permissionId.getValue());
        }
        return permissionIds;
    }

    private Set<String> mapResourceIds(UserIdDomainValueObj userId) {
        Set<String> resourceIds = new LinkedHashSet<>();
        for (ResourceIdDomainValueObj resourceId : authQueryRepository.findResourceIdsByUserId(userId)) {
            resourceIds.add(resourceId.getValue());
        }
        return resourceIds;
    }

    /**
     * 解析会话有效期：优先取系统设置 {@code auth.security.sessionTtl}（分钟），未设置/非法时回落为配置默认值。
     */
    private Duration resolveSessionTtl() {
        long minutes = readLongSystemSetting(CODE_SESSION_TTL, -1);
        if (minutes <= 0) {
            return authTokenPolicy.getSessionTtl();
        }
        return Duration.ofMinutes(minutes);
    }

    /**
     * 读取系统级设置项的数值，未设置、设置缺失或解析失败时返回 fallback。
     */
    private String readUserSetting(String code, String userId) {
        if (settingValueService == null || userId == null || userId.isBlank()) {
            return "";
        }
        try {
            return unwrapJsonString(settingValueService.getUserSetting(code, userId));
        } catch (RuntimeException e) {
            domainLogger.warn("读取用户设置失败 code={} userId={}", code, userId);
            return "";
        }
    }

    private String unwrapJsonString(SettingAppDto setting) {
        if (setting == null || setting.getValueJson() == null || setting.getValueJson().isBlank()) {
            return "";
        }
        String raw = setting.getValueJson().trim();
        if ((raw.startsWith("\"") && raw.endsWith("\"")) || (raw.startsWith("'") && raw.endsWith("'"))) {
            raw = raw.substring(1, raw.length() - 1).trim();
        }
        return raw;
    }

    private String readStringSystemSetting(String code) {
        if (settingValueService == null) {
            return "";
        }
        try {
            return unwrapJsonString(settingValueService.getSystemSetting(code));
        } catch (RuntimeException e) {
            domainLogger.warn("读取系统设置失败 code={}", code);
            return "";
        }
    }

    /**
     * 读取系统级设置项的数值，未设置、设置缺失或解析失败时返回 fallback。
     */
    private long readLongSystemSetting(String code, long fallback) {
        if (settingValueService == null) {
            return fallback;
        }
        try {
            SettingAppDto result = settingValueService.getSystemSetting(code);
            if (result == null || result.getValueJson() == null || result.getValueJson().isBlank()) {
                return fallback;
            }
            String raw = result.getValueJson().trim();
            if ((raw.startsWith("\"") && raw.endsWith("\"")) || (raw.startsWith("'") && raw.endsWith("'"))) {
                raw = raw.substring(1, raw.length() - 1).trim();
            }
            return Long.parseLong(raw);
        } catch (RuntimeException e) {
            domainLogger.warn("读取系统设置失败 code={} fallback={}", code, fallback);
            return fallback;
        }
    }

}
