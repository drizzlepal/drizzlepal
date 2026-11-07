package com.drizzlepal.domains.auth.application.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.model.AuthLoginAuditEventAppModel;
import com.drizzlepal.domains.auth.application.model.AuthTokenPolicyAppModel;
import com.drizzlepal.domains.auth.application.port.LoginAuditRecorderAppPort;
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
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class AuthAppServiceImpl implements AuthAppService, ApplicationService {

    /**
     * 会话TTL系统设置编码
     */
    private static final String CODE_SESSION_TTL = "auth.security.sessionTtl";

    /**
     * 最大登录尝试次数系统设置编码
     */
    private static final String CODE_MAX_LOGIN_ATTEMPTS = "auth.security.maxLoginAttempts";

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
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /**
     * 认证审计上报端口
     */
    private final LoginAuditRecorderAppPort loginAuditRecorder;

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
     * @param loginAuditRecorder     认证审计上报端口
     */
    public AuthAppServiceImpl(UserRepositoryDomainRepository userRepository,
            SessionRepositoryDomainRepository sessionRepository,
            RefreshTokenRepositoryDomainRepository refreshTokenRepository,
            AuthQueryRepositoryDomainRepository authQueryRepository, PasswordEncoderDomainPort passwordEncoder,
            IdentifierGeneratorDomainPort identifierGenerator, RefreshTokenGeneratorAppPort refreshTokenGenerator,
            RefreshTokenHasherAppPort refreshTokenHasher, TokenCodec tokenCodec,
            AuthTokenPolicyAppModel authTokenPolicy, AuthDomainAppService authDomainService,
            SettingValueAppService settingValueService, DomainLogger domainLogger,
            LoginAuditRecorderAppPort loginAuditRecorder) {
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
        this.domainLogger = domainLogger;
        this.loginAuditRecorder = loginAuditRecorder;
    }

    @Override
    public AuthenticationInfoAppDto getAuthenticationInfo(GetAuthenticationInfoAppDto command) {
        AccessToken payload = tokenCodec.decode(command.getAccessToken());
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
    public AuthTokenAppDto login(LoginAppDto command) {
        long start = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();
        int maxLoginAttempts = (int) readLongSystemSetting(CODE_MAX_LOGIN_ATTEMPTS, DEFAULT_MAX_LOGIN_ATTEMPTS);
        Duration lockoutDuration = Duration
                .ofMinutes(readLongSystemSetting(CODE_LOCKOUT_MINUTES, DEFAULT_LOCKOUT_MINUTES));
        Optional<UserDomainAggregate> candidate = userRepository.findByUsernameOrId(command.getIdentifier());
        UserDomainAggregate user;
        try {
            user = authDomainService.authenticate(candidate, command.getPassword(), passwordEncoder, maxLoginAttempts,
                    lockoutDuration, now);
        } catch (AccountLockedExceptionDomainException e) {
            candidate.ifPresent(userRepository::save);
            domainLogger.audit("登录失败（锁定） identifier={} clientIp={}", command.getIdentifier(), command.getClientIp());
            recordLoginAudit(EVENT_LOGIN_LOCKED, command, null, null, e.getMessage());
            throw e;
        } catch (AuthenticationFailedExceptionDomainException | InactiveUserExceptionDomainException e) {
            candidate.ifPresent(userRepository::save);
            domainLogger.audit("登录失败 identifier={} clientIp={}", command.getIdentifier(), command.getClientIp());
            recordLoginAudit(EVENT_LOGIN_FAIL, command, null, null, e.getMessage());
            throw e;
        }
        userRepository.save(user);
        SessionDomainAggregate session = buildSession(user, command, now, resolveSessionTtl());
        String rawRefreshToken = refreshTokenGenerator.generate();
        RefreshTokenDomainAggregate refreshToken = buildRefreshToken(session.getId(), rawRefreshToken, null, now,
                session.getExpiresAt());
        sessionRepository.save(session);
        refreshTokenRepository.save(refreshToken);
        recordLoginAudit(EVENT_LOGIN_SUCCESS, command, user, session.getId().getValue(), null);
        domainLogger.trace(System.currentTimeMillis() - start, "登录成功",
                Map.of("userId", user.getId().getValue(), "sessionId", session.getId().getValue(), "username",
                        user.getUsername(), "deviceType", command.getDeviceType(), "clientIp", command.getClientIp()));
        return buildTokenResult(user, session, rawRefreshToken, refreshToken.getExpiresAt(), now);
    }

    @Override
    public AuthTokenAppDto refresh(RefreshAccessTokenAppDto command) {
        try {
            return doRefresh(command);
        } catch (InvalidRefreshTokenExceptionDomainException | InvalidSessionExceptionDomainException
                | InactiveUserExceptionDomainException e) {
            loginAuditRecorder.record(new AuthLoginAuditEventAppModel(EVENT_REFRESH_REJECT, null, null, null, null,
                    null, null, null, null, e.getMessage()));
            throw e;
        }
    }

    private AuthTokenAppDto doRefresh(RefreshAccessTokenAppDto command) {
        long start = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();
        RefreshTokenDomainAggregate refreshToken = loadRefreshToken(command.getRefreshToken(), now);
        SessionDomainAggregate session = loadSession(refreshToken.getSessionId(), now);
        UserDomainAggregate user = loadUser(session.getUserId());
        authDomainService.ensureUserActive(user);
        refreshTokenRepository.revokeById(refreshToken.getId());
        SessionDomainAggregate updatedSession = touchSession(session, now);
        sessionRepository.save(updatedSession);
        String nextRawRefreshToken = refreshTokenGenerator.generate();
        RefreshTokenDomainAggregate nextRefreshToken = buildRefreshToken(session.getId(), nextRawRefreshToken,
                refreshToken.getId(), now, updatedSession.getExpiresAt());
        refreshTokenRepository.save(nextRefreshToken);
        domainLogger.trace(System.currentTimeMillis() - start, "刷新令牌成功",
                Map.of("userId", user.getId().getValue(), "sessionId", updatedSession.getId().getValue()));
        return buildTokenResult(user, updatedSession, nextRawRefreshToken, nextRefreshToken.getExpiresAt(), now);
    }

    @Override
    public void logout(LogoutAppDto command) {
        long start = System.currentTimeMillis();
        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(command.getSessionId());
        sessionRepository.revokeById(sessionId);
        refreshTokenRepository.revokeBySessionId(sessionId);
        loginAuditRecorder.record(new AuthLoginAuditEventAppModel(EVENT_LOGOUT, null, null, null, sessionId.getValue(),
                null, null, null, null, null));
        domainLogger.trace(System.currentTimeMillis() - start, "退出登录", Map.of("sessionId", sessionId.getValue()));
    }

    @Override
    public void logoutAll(LogoutAllAppDto command) {
        long start = System.currentTimeMillis();
        UserIdDomainValueObj userId = new UserIdDomainValueObj(command.getUserId());
        for (SessionDomainAggregate session : sessionRepository.findActiveByUserId(userId)) {
            refreshTokenRepository.revokeBySessionId(session.getId());
        }
        sessionRepository.revokeByUserId(userId);
        loginAuditRecorder.record(new AuthLoginAuditEventAppModel(EVENT_LOGOUT_ALL, null, command.getUserId(), null,
                null, null, null, null, null, null));
        domainLogger.trace(System.currentTimeMillis() - start, "退出全部登录", Map.of("userId", userId.getValue()));
    }

    /** 登录成功。 */
    private static final String EVENT_LOGIN_SUCCESS = "LOGIN_SUCCESS";

    /** 登录失败（密码错误/账号不存在/账号停用）。 */
    private static final String EVENT_LOGIN_FAIL = "LOGIN_FAIL";

    /** 登录失败（账号锁定）。 */
    private static final String EVENT_LOGIN_LOCKED = "LOGIN_LOCKED";

    /** 退出登录（单会话）。 */
    private static final String EVENT_LOGOUT = "LOGOUT";

    /** 退出全部登录。 */
    private static final String EVENT_LOGOUT_ALL = "LOGOUT_ALL";

    /** 刷新令牌被拒。 */
    private static final String EVENT_REFRESH_REJECT = "REFRESH_REJECT";

    /** 上报认证审计事件（由基础设施适配器吞住投递异常）。 */
    private void recordLoginAudit(String eventType, LoginAppDto command, UserDomainAggregate user, String sessionId,
            String failReason) {
        loginAuditRecorder.record(new AuthLoginAuditEventAppModel(eventType, command.getIdentifier(),
                user == null ? null : user.getId().getValue(), user == null ? null : user.getUsername(), sessionId,
                command.getDeviceType(), command.getDeviceId(), command.getClientIp(), command.getUserAgent(),
                failReason));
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
                sessionId, refreshTokenHasher.hash(rawRefreshToken), expiresAt, rotatedFromId, null);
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
        RefreshTokenDomainAggregate refreshToken = refreshTokenRepository.findActiveByTokenHash(tokenHash)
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
