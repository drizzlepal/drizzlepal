package com.drizzlepal.domains.auth.domain.application.service;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.application.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.domain.application.command.LoginCommand;
import com.drizzlepal.domains.auth.domain.application.command.LogoutAllCommand;
import com.drizzlepal.domains.auth.domain.application.command.LogoutCommand;
import com.drizzlepal.domains.auth.domain.application.command.RefreshAccessTokenCommand;
import com.drizzlepal.domains.auth.domain.application.model.AuthTokenPolicy;
import com.drizzlepal.domains.auth.domain.application.result.AuthenticationInfoResult;
import com.drizzlepal.domains.auth.domain.application.result.AuthTokenResult;
import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedException;
import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenException;
import com.drizzlepal.domains.auth.domain.exception.InvalidSessionException;
import com.drizzlepal.domains.auth.domain.model.AccessTokenPayload;
import com.drizzlepal.domains.auth.domain.model.PermissionId;
import com.drizzlepal.domains.auth.domain.model.RefreshToken;
import com.drizzlepal.domains.auth.domain.model.RefreshTokenId;
import com.drizzlepal.domains.auth.domain.model.ResourceId;
import com.drizzlepal.domains.auth.domain.model.RoleId;
import com.drizzlepal.domains.auth.domain.model.Session;
import com.drizzlepal.domains.auth.domain.model.SessionId;
import com.drizzlepal.domains.auth.domain.model.SessionStatus;
import com.drizzlepal.domains.auth.domain.model.User;
import com.drizzlepal.domains.auth.domain.model.UserId;
import com.drizzlepal.domains.auth.domain.port.AccessTokenCodec;
import com.drizzlepal.domains.auth.domain.port.IdentifierGenerator;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.port.RefreshTokenGenerator;
import com.drizzlepal.domains.auth.domain.port.RefreshTokenHasher;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepository;
import com.drizzlepal.domains.auth.domain.repository.SessionRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.domain.service.AuthDomainService;

public class AuthApplicationServiceImpl implements AuthApplicationService {

    private final UserRepository userRepository;

    private final SessionRepository sessionRepository;

    private final RefreshTokenRepository refreshTokenRepository;

    private final AuthQueryRepository authQueryRepository;

    private final PasswordEncoder passwordEncoder;

    private final IdentifierGenerator identifierGenerator;

    private final RefreshTokenGenerator refreshTokenGenerator;

    private final RefreshTokenHasher refreshTokenHasher;

    private final AccessTokenCodec accessTokenCodec;

    private final AuthTokenPolicy authTokenPolicy;

    private final AuthDomainService authDomainService;

    public AuthApplicationServiceImpl(UserRepository userRepository, SessionRepository sessionRepository,
            RefreshTokenRepository refreshTokenRepository, AuthQueryRepository authQueryRepository,
            PasswordEncoder passwordEncoder, IdentifierGenerator identifierGenerator,
            RefreshTokenGenerator refreshTokenGenerator, RefreshTokenHasher refreshTokenHasher,
            AccessTokenCodec accessTokenCodec, AuthTokenPolicy authTokenPolicy,
            AuthDomainService authDomainService) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.authQueryRepository = authQueryRepository;
        this.passwordEncoder = passwordEncoder;
        this.identifierGenerator = identifierGenerator;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.refreshTokenHasher = refreshTokenHasher;
        this.accessTokenCodec = accessTokenCodec;
        this.authTokenPolicy = authTokenPolicy;
        this.authDomainService = authDomainService;
    }

    @Override
    public AuthenticationInfoResult getAuthenticationInfo(GetAuthenticationInfoCommand command) {
        AccessTokenPayload payload = accessTokenCodec.decode(command.getAccessToken());
        Session session = loadSession(new SessionId(payload.getSessionId()), LocalDateTime.now());
        User user = loadUser(new UserId(payload.getUserId()));
        authDomainService.ensureUserActive(user);
        Set<String> roleIds = mapRoleIds(user);
        Set<String> permissionIds = mapPermissionIds(user.getId());
        Set<String> resourceIds = mapResourceIds(user.getId());
        return new AuthenticationInfoResult(user.getId().getValue(), user.getUsername(), session.getId().getValue(),
                roleIds, permissionIds, resourceIds);
    }

    @Override
    public AuthTokenResult login(LoginCommand command) {
        User user = authDomainService.authenticate(userRepository.findByUsername(command.getUsername()),
                command.getPassword(), passwordEncoder);
        LocalDateTime now = LocalDateTime.now();
        Session session = buildSession(user, command, now);
        String rawRefreshToken = refreshTokenGenerator.generate();
        RefreshToken refreshToken = buildRefreshToken(session.getId(), rawRefreshToken, null, now);
        sessionRepository.save(session);
        refreshTokenRepository.save(refreshToken);
        return buildTokenResult(user, session, rawRefreshToken, refreshToken.getExpiresAt(), now);
    }

    @Override
    public AuthTokenResult refresh(RefreshAccessTokenCommand command) {
        LocalDateTime now = LocalDateTime.now();
        RefreshToken refreshToken = loadRefreshToken(command.getRefreshToken(), now);
        Session session = loadSession(refreshToken.getSessionId(), now);
        User user = loadUser(session.getUserId());
        authDomainService.ensureUserActive(user);
        refreshTokenRepository.revokeById(refreshToken.getId());
        Session updatedSession = touchSession(session, now);
        sessionRepository.save(updatedSession);
        String nextRawRefreshToken = refreshTokenGenerator.generate();
        RefreshToken nextRefreshToken = buildRefreshToken(session.getId(), nextRawRefreshToken,
                refreshToken.getId(), now);
        refreshTokenRepository.save(nextRefreshToken);
        return buildTokenResult(user, updatedSession, nextRawRefreshToken, nextRefreshToken.getExpiresAt(), now);
    }

    @Override
    public void logout(LogoutCommand command) {
        SessionId sessionId = new SessionId(command.getSessionId());
        sessionRepository.revokeById(sessionId);
        refreshTokenRepository.revokeBySessionId(sessionId);
    }

    @Override
    public void logoutAll(LogoutAllCommand command) {
        UserId userId = new UserId(command.getUserId());
        for (Session session : sessionRepository.findActiveByUserId(userId)) {
            refreshTokenRepository.revokeBySessionId(session.getId());
        }
        sessionRepository.revokeByUserId(userId);
    }

    private Session buildSession(User user, LoginCommand command, LocalDateTime now) {
        LocalDateTime expiresAt = now.plus(authTokenPolicy.getSessionTtl());
        return new Session(new SessionId(identifierGenerator.generate()), user.getId(), command.getDeviceType(),
                command.getDeviceId(), command.getClientIp(), command.getUserAgent(), SessionStatus.ACTIVE, now, now,
                expiresAt, null);
    }

    private RefreshToken buildRefreshToken(SessionId sessionId, String rawRefreshToken, RefreshTokenId rotatedFromId,
            LocalDateTime now) {
        return new RefreshToken(new RefreshTokenId(identifierGenerator.generate()), sessionId,
                refreshTokenHasher.hash(rawRefreshToken), now.plus(authTokenPolicy.getRefreshTokenTtl()),
                rotatedFromId, null);
    }

    private AuthTokenResult buildTokenResult(User user, Session session, String rawRefreshToken,
            LocalDateTime refreshTokenExpiresAt, LocalDateTime now) {
        LocalDateTime accessTokenExpiresAt = now.plus(authTokenPolicy.getAccessTokenTtl());
        AccessTokenPayload payload = new AccessTokenPayload(user.getId().getValue(), session.getId().getValue(),
                user.getUsername(), now, accessTokenExpiresAt);
        String accessToken = accessTokenCodec.issue(payload);
        return new AuthTokenResult(user.getId().getValue(), session.getId().getValue(), accessToken,
                accessTokenExpiresAt, rawRefreshToken, refreshTokenExpiresAt);
    }

    private RefreshToken loadRefreshToken(String rawRefreshToken, LocalDateTime now) {
        String tokenHash = refreshTokenHasher.hash(rawRefreshToken);
        RefreshToken refreshToken = refreshTokenRepository.findActiveByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenException("刷新令牌不存在"));
        authDomainService.ensureRefreshTokenValid(refreshToken, now);
        return refreshToken;
    }

    private Session loadSession(SessionId sessionId, LocalDateTime now) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new InvalidSessionException("会话不存在"));
        authDomainService.ensureSessionValid(session, now);
        return session;
    }

    private User loadUser(UserId userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AuthenticationFailedException("用户不存在"));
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

}
