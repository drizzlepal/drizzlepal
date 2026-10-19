package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.model.AuthLoginAuditEvent;
import com.drizzlepal.domains.auth.application.model.AuthTokenPolicy;
import com.drizzlepal.domains.auth.application.model.RefreshToken;
import com.drizzlepal.domains.auth.application.model.RefreshTokenId;
import com.drizzlepal.domains.auth.application.model.Session;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.application.model.SessionStatus;
import com.drizzlepal.domains.auth.application.port.LoginAuditRecorder;
import com.drizzlepal.domains.auth.application.port.RefreshTokenGenerator;
import com.drizzlepal.domains.auth.application.port.RefreshTokenHasher;
import com.drizzlepal.domains.auth.application.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.application.repository.RefreshTokenRepository;
import com.drizzlepal.domains.auth.application.repository.SessionRepository;
import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.command.LoginCommand;
import com.drizzlepal.domains.auth.application.service.command.LogoutAllCommand;
import com.drizzlepal.domains.auth.application.service.command.LogoutCommand;
import com.drizzlepal.domains.auth.application.service.command.RefreshAccessTokenCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthTokenResult;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.drizzlepal.domains.auth.domain.exception.AccountLockedException;
import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedException;
import com.drizzlepal.domains.auth.domain.exception.InactiveUserException;
import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenException;
import com.drizzlepal.domains.auth.domain.exception.InvalidSessionException;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.IdentifierGenerator;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.domain.service.AuthDomainService;

public class AuthApplicationServiceImpl extends AbstractApplicationService implements AuthApplicationService {

    private static final String CODE_SESSION_TTL = "auth.security.sessionTtl";

    private static final String CODE_MAX_LOGIN_ATTEMPTS = "auth.security.maxLoginAttempts";

    private static final String CODE_LOCKOUT_MINUTES = "auth.security.lockoutMinutes";

    private static final long DEFAULT_MAX_LOGIN_ATTEMPTS = 5L;

    private static final long DEFAULT_LOCKOUT_MINUTES = 30L;

    private final UserRepository userRepository;

    private final SessionRepository sessionRepository;

    private final RefreshTokenRepository refreshTokenRepository;

    private final AuthQueryRepository authQueryRepository;

    private final PasswordEncoder passwordEncoder;

    private final IdentifierGenerator identifierGenerator;

    private final RefreshTokenGenerator refreshTokenGenerator;

    private final RefreshTokenHasher refreshTokenHasher;

    private final TokenCodec tokenCodec;

    private final AuthTokenPolicy authTokenPolicy;

    private final AuthDomainService authDomainService;

    private final SettingValueService settingValueService;

    private final DomainLogger domainLogger;

    private final LoginAuditRecorder loginAuditRecorder;

    /**
     * 构造认证应用服务。
     *
     * @param userRepository
     *        用户仓储
     * @param sessionRepository
     *        会话仓储
     * @param refreshTokenRepository
     *        刷新令牌仓储
     * @param authQueryRepository
     *        认证查询仓储
     * @param passwordEncoder
     *        密码编码器
     * @param identifierGenerator
     *        标识生成器
     * @param refreshTokenGenerator
     *        刷新令牌生成器
     * @param refreshTokenHasher
     *        刷新令牌哈希器
     * @param tokenCodec
     *        令牌编解码器
     * @param authTokenPolicy
     *        令牌策略
     * @param authDomainService
     *        认证领域服务
     * @param settingValueService
     *        设置值服务
     * @param domainLogger
     *        领域日志
     * @param loginAuditRecorder
     *        认证审计上报端口
     */
    public AuthApplicationServiceImpl(UserRepository userRepository, SessionRepository sessionRepository,
            RefreshTokenRepository refreshTokenRepository, AuthQueryRepository authQueryRepository,
            PasswordEncoder passwordEncoder, IdentifierGenerator identifierGenerator,
            RefreshTokenGenerator refreshTokenGenerator, RefreshTokenHasher refreshTokenHasher, TokenCodec tokenCodec,
            AuthTokenPolicy authTokenPolicy, AuthDomainService authDomainService,
            SettingValueService settingValueService, DomainLogger domainLogger, LoginAuditRecorder loginAuditRecorder) {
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
    public AuthenticationInfoResult getAuthenticationInfo(GetAuthenticationInfoCommand command) {
        AccessToken payload = tokenCodec.decode(command.getAccessToken());
        SessionId sessionId = new SessionId(payload.getSessionId());
        UserId userId = new UserId(payload.getUserId());
        Session session = loadSession(sessionId, LocalDateTime.now());
        User user = loadUser(userId);
        authDomainService.ensureUserActive(user);
        Set<String> roleIds = mapRoleIds(user);
        Set<String> permissionIds = mapPermissionIds(userId);
        Set<String> resourceIds = mapResourceIds(userId);
        domainLogger.info("获取认证信息 userId={} sessionId={}", user.getId().getValue(), session.getId().getValue());
        return new AuthenticationInfoResult(user.getId().getValue(), user.getUsername(), session.getId().getValue(),
                roleIds, permissionIds, resourceIds);
    }

    @Override
    public AuthTokenResult login(LoginCommand command) {
        LocalDateTime now = LocalDateTime.now();
        int maxLoginAttempts = (int) readLongSystemSetting(CODE_MAX_LOGIN_ATTEMPTS, DEFAULT_MAX_LOGIN_ATTEMPTS);
        Duration lockoutDuration = Duration
                .ofMinutes(readLongSystemSetting(CODE_LOCKOUT_MINUTES, DEFAULT_LOCKOUT_MINUTES));
        Optional<User> candidate = userRepository.findByUsernameOrId(command.getIdentifier());
        User user;
        try {
            user = authDomainService.authenticate(candidate, command.getPassword(), passwordEncoder, maxLoginAttempts,
                    lockoutDuration, now);
        } catch (AccountLockedException e) {
            candidate.ifPresent(userRepository::save);
            domainLogger.audit("登录失败（锁定） identifier={} clientIp={}", command.getIdentifier(), command.getClientIp());
            recordLoginAudit(EVENT_LOGIN_LOCKED, command, null, null, e.getMessage());
            throw e;
        } catch (AuthenticationFailedException | InactiveUserException e) {
            candidate.ifPresent(userRepository::save);
            domainLogger.audit("登录失败 identifier={} clientIp={}", command.getIdentifier(), command.getClientIp());
            recordLoginAudit(EVENT_LOGIN_FAIL, command, null, null, e.getMessage());
            throw e;
        }
        userRepository.save(user);
        Session session = buildSession(user, command, now, resolveSessionTtl());
        String rawRefreshToken = refreshTokenGenerator.generate();
        RefreshToken refreshToken = buildRefreshToken(session.getId(), rawRefreshToken, null, now,
                session.getExpiresAt());
        sessionRepository.save(session);
        refreshTokenRepository.save(refreshToken);
        domainLogger.operation("登录成功 userId={} sessionId={} username={} deviceType={} clientIp={}",
                user.getId().getValue(), session.getId().getValue(), user.getUsername(), command.getDeviceType(),
                command.getClientIp());
        recordLoginAudit(EVENT_LOGIN_SUCCESS, command, user, session.getId().getValue(), null);
        return buildTokenResult(user, session, rawRefreshToken, refreshToken.getExpiresAt(), now);
    }

    @Override
    public AuthTokenResult refresh(RefreshAccessTokenCommand command) {
        try {
            return doRefresh(command);
        } catch (InvalidRefreshTokenException | InvalidSessionException | InactiveUserException e) {
            loginAuditRecorder.record(new AuthLoginAuditEvent(EVENT_REFRESH_REJECT, null, null, null, null, null,
                    null, null, null, e.getMessage()));
            throw e;
        }
    }

    private AuthTokenResult doRefresh(RefreshAccessTokenCommand command) {
        LocalDateTime now = LocalDateTime.now();
        RefreshToken refreshToken = loadRefreshToken(command.getRefreshToken(), now);
        Session session = loadSession(refreshToken.getSessionId(), now);
        User user = loadUser(session.getUserId());
        authDomainService.ensureUserActive(user);
        refreshTokenRepository.revokeById(refreshToken.getId());
        Session updatedSession = touchSession(session, now);
        sessionRepository.save(updatedSession);
        String nextRawRefreshToken = refreshTokenGenerator.generate();
        RefreshToken nextRefreshToken = buildRefreshToken(session.getId(), nextRawRefreshToken, refreshToken.getId(),
                now, updatedSession.getExpiresAt());
        refreshTokenRepository.save(nextRefreshToken);
        domainLogger.operation("刷新令牌成功 userId={} sessionId={}", user.getId().getValue(),
                updatedSession.getId().getValue());
        return buildTokenResult(user, updatedSession, nextRawRefreshToken, nextRefreshToken.getExpiresAt(), now);
    }

    @Override
    public void logout(LogoutCommand command) {
        SessionId sessionId = new SessionId(command.getSessionId());
        sessionRepository.revokeById(sessionId);
        refreshTokenRepository.revokeBySessionId(sessionId);
        domainLogger.operation("退出登录 sessionId={}", sessionId.getValue());
        loginAuditRecorder.record(new AuthLoginAuditEvent(EVENT_LOGOUT, null, null, null, sessionId.getValue(), null,
                null, null, null, null));
    }

    @Override
    public void logoutAll(LogoutAllCommand command) {
        UserId userId = new UserId(command.getUserId());
        for (Session session : sessionRepository.findActiveByUserId(userId)) {
            refreshTokenRepository.revokeBySessionId(session.getId());
        }
        sessionRepository.revokeByUserId(userId);
        domainLogger.operation("退出全部登录 userId={}", userId.getValue());
        loginAuditRecorder.record(new AuthLoginAuditEvent(EVENT_LOGOUT_ALL, null, command.getUserId(), null, null,
                null, null, null, null, null));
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
    private void recordLoginAudit(String eventType, LoginCommand command, User user, String sessionId,
            String failReason) {
        loginAuditRecorder.record(new AuthLoginAuditEvent(eventType, command.getIdentifier(),
                user == null ? null : user.getId().getValue(), user == null ? null : user.getUsername(), sessionId,
                command.getDeviceType(), command.getDeviceId(), command.getClientIp(), command.getUserAgent(),
                failReason));
    }

    private Session buildSession(User user, LoginCommand command, LocalDateTime now, Duration sessionTtl) {
        LocalDateTime expiresAt = now.plus(sessionTtl);
        return new Session(new SessionId(identifierGenerator.generate()), user.getId(), command.getDeviceType(),
                command.getDeviceId(), command.getClientIp(), command.getUserAgent(), SessionStatus.ACTIVE, now, now,
                expiresAt, null);
    }

    private RefreshToken buildRefreshToken(SessionId sessionId, String rawRefreshToken, RefreshTokenId rotatedFromId,
            LocalDateTime now, LocalDateTime sessionExpiresAt) {
        LocalDateTime expiresAt = cap(now.plus(authTokenPolicy.getRefreshTokenTtl()), sessionExpiresAt);
        return new RefreshToken(new RefreshTokenId(identifierGenerator.generate()), sessionId,
                refreshTokenHasher.hash(rawRefreshToken), expiresAt, rotatedFromId, null);
    }

    private AuthTokenResult buildTokenResult(User user, Session session, String rawRefreshToken,
            LocalDateTime refreshTokenExpiresAt, LocalDateTime now) {
        LocalDateTime accessTokenExpiresAt = cap(now.plus(authTokenPolicy.getAccessTokenTtl()), session.getExpiresAt());
        AccessToken payload = new AccessToken(user.getId().getValue(), session.getId().getValue(), user.getUsername(),
                now, accessTokenExpiresAt);
        String accessToken = tokenCodec.issue(payload);
        return new AuthTokenResult(user.getId().getValue(), session.getId().getValue(), accessToken,
                accessTokenExpiresAt, rawRefreshToken, refreshTokenExpiresAt);
    }

    /**
     * 将到期时间限制在会话到期时间内：任何令牌都不得比会话存活更久，保证 系统设置 {@code auth.security.sessionTtl}
     * 作为整体会话时长的语义有效。
     */
    private LocalDateTime cap(LocalDateTime expiresAt, LocalDateTime sessionExpiresAt) {
        return expiresAt.isAfter(sessionExpiresAt) ? sessionExpiresAt : expiresAt;
    }

    private RefreshToken loadRefreshToken(String rawRefreshToken, LocalDateTime now) {
        String tokenHash = refreshTokenHasher.hash(rawRefreshToken);
        RefreshToken refreshToken = refreshTokenRepository.findActiveByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenException("刷新令牌不存在"));
        refreshToken.ensureRefreshTokenValid(now);
        return refreshToken;
    }

    private Session loadSession(SessionId sessionId, LocalDateTime now) {
        Session session = sessionRepository.findById(sessionId).orElseThrow(() -> new InvalidSessionException("会话不存在"));
        session.ensureSessionValid(now);
        return session;
    }

    private User loadUser(UserId userId) {
        return userRepository.findById(userId).orElseThrow(() -> new AuthenticationFailedException("用户不存在"));
    }

    private Session touchSession(Session session, LocalDateTime now) {
        return new Session(session.getId(), session.getUserId(), session.getDeviceType(), session.getDeviceId(),
                session.getClientIp(), session.getUserAgent(), session.getStatus(), session.getIssuedAt(), now,
                session.getExpiresAt(), session.getRevokedAt());
    }

    private Set<String> mapRoleIds(User user) {
        Set<String> roleIds = new LinkedHashSet<>();
        for (RoleId roleId : user.getRoleIds()) {
            roleIds.add(roleId.getValue());
        }
        return roleIds;
    }

    private Set<String> mapPermissionIds(UserId userId) {
        Set<String> permissionIds = new LinkedHashSet<>();
        for (PermissionId permissionId : authQueryRepository.findPermissionIdsByUserId(userId)) {
            permissionIds.add(permissionId.getValue());
        }
        return permissionIds;
    }

    private Set<String> mapResourceIds(UserId userId) {
        Set<String> resourceIds = new LinkedHashSet<>();
        for (ResourceId resourceId : authQueryRepository.findResourceIdsByUserId(userId)) {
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
            SettingResult result = settingValueService.getSystemSetting(code);
            if (result == null || result.valueJson() == null || result.valueJson().isBlank()) {
                return fallback;
            }
            String raw = result.valueJson().trim();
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
