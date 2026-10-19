package com.drizzlepal.domains.auth.application.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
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
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;
import com.drizzlepal.domains.auth.application.service.result.AuthTokenResult;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.SettingType;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.IdentifierGenerator;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.domain.service.AuthDomainService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthApplicationServiceImplTest {

    private UserRepository userRepository;
    private SessionRepository sessionRepository;
    private RefreshTokenRepository refreshTokenRepository;
    private AuthQueryRepository authQueryRepository;
    private PasswordEncoder passwordEncoder;
    private IdentifierGenerator identifierGenerator;
    private RefreshTokenGenerator refreshTokenGenerator;
    private RefreshTokenHasher refreshTokenHasher;
    private TokenCodec tokenCodec;
    private AuthTokenPolicy authTokenPolicy;
    private AuthDomainService authDomainService;
    private SettingValueService settingValueService;
    private DomainLogger domainLogger;
    private AuthApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        sessionRepository = mock(SessionRepository.class);
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        authQueryRepository = mock(AuthQueryRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        identifierGenerator = mock(IdentifierGenerator.class);
        refreshTokenGenerator = mock(RefreshTokenGenerator.class);
        refreshTokenHasher = mock(RefreshTokenHasher.class);
        tokenCodec = mock(TokenCodec.class);
        authTokenPolicy = mock(AuthTokenPolicy.class);
        authDomainService = mock(AuthDomainService.class);
        settingValueService = mock(SettingValueService.class);
        domainLogger = mock(DomainLogger.class);
        service = new AuthApplicationServiceImpl(userRepository, sessionRepository, refreshTokenRepository,
                authQueryRepository, passwordEncoder, identifierGenerator, refreshTokenGenerator, refreshTokenHasher,
                tokenCodec, authTokenPolicy, authDomainService, settingValueService, domainLogger,
                mock(LoginAuditRecorder.class));
    }

    @Test
    void loginSuccess() {
        LoginCommand command = new LoginCommand("testuser", "password", "mobile", "d1", "127.0.0.1", "Mozilla/5.0");
        UserId userId = new UserId("u1");
        Set<RoleId> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleId("r1"));
        User user = new User(userId, "testuser", mock(Password.class), "t@t.com", "123", roleIds, UserStatus.ACTIVE);
        when(userRepository.findByUsernameOrId("testuser")).thenReturn(Optional.of(user));
        when(authDomainService.authenticate(any(), anyString(), any(), anyInt(), any(Duration.class),
                any(LocalDateTime.class))).thenReturn(user);
        when(identifierGenerator.generate()).thenReturn("sid1", "rtid1");
        when(refreshTokenGenerator.generate()).thenReturn("raw-rt");
        when(refreshTokenHasher.hash("raw-rt")).thenReturn("hashed-rt");
        when(authTokenPolicy.getSessionTtl()).thenReturn(Duration.ofDays(30));
        when(authTokenPolicy.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));
        when(authTokenPolicy.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(30));
        when(tokenCodec.issue(any(AccessToken.class))).thenReturn("jwt-token");

        AuthTokenResult result = service.login(command);

        TestIo.input("username", "testuser");
        TestIo.input("rawPassword", "password");
        TestIo.input("deviceType", "mobile");
        TestIo.output("userId", result.getUserId());
        TestIo.output("sessionId", result.getSessionId());
        TestIo.output("accessToken", result.getAccessToken());
        TestIo.output("refreshToken", result.getRefreshToken());
        assertNotNull(result);
        assertEquals("u1", result.getUserId());
        assertNotNull(result.getSessionId());
        assertEquals("jwt-token", result.getAccessToken());
        assertEquals("raw-rt", result.getRefreshToken());
        verify(userRepository).findByUsernameOrId("testuser");
        verify(authDomainService).authenticate(any(), eq("password"), eq(passwordEncoder), anyInt(),
                any(Duration.class), any(LocalDateTime.class));
        verify(sessionRepository).save(any(Session.class));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void loginSuccessWithUserId() {
        LoginCommand command = new LoginCommand("u1", "password", "mobile", "d1", "127.0.0.1", "Mozilla/5.0");
        UserId userId = new UserId("u1");
        Set<RoleId> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleId("r1"));
        User user = new User(userId, "testuser", mock(Password.class), "t@t.com", "123", roleIds, UserStatus.ACTIVE);
        when(userRepository.findByUsernameOrId("u1")).thenReturn(Optional.of(user));
        when(authDomainService.authenticate(any(), anyString(), any(), anyInt(), any(Duration.class),
                any(LocalDateTime.class))).thenReturn(user);
        when(identifierGenerator.generate()).thenReturn("sid1", "rtid1");
        when(refreshTokenGenerator.generate()).thenReturn("raw-rt");
        when(refreshTokenHasher.hash("raw-rt")).thenReturn("hashed-rt");
        when(authTokenPolicy.getSessionTtl()).thenReturn(Duration.ofDays(30));
        when(authTokenPolicy.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));
        when(authTokenPolicy.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(30));
        when(tokenCodec.issue(any(AccessToken.class))).thenReturn("jwt-token");

        AuthTokenResult result = service.login(command);

        TestIo.input("identifier", "u1");
        TestIo.output("userId", result.getUserId());
        assertNotNull(result);
        assertEquals("u1", result.getUserId());
        verify(userRepository).findByUsernameOrId("u1");
    }

    @Test
    void refreshSuccess() {
        RefreshAccessTokenCommand command = new RefreshAccessTokenCommand("old-raw-rt");
        SessionId sessionId = new SessionId("sid1");
        RefreshTokenId oldRefreshTokenId = new RefreshTokenId("old-rt-id");
        UserId userId = new UserId("u1");
        User user = new User(userId, "testuser", mock(Password.class), "t@t.com", "123", new LinkedHashSet<>(),
                UserStatus.ACTIVE);
        LocalDateTime future = LocalDateTime.now().plusDays(7);
        RefreshToken oldRefreshToken = new RefreshToken(oldRefreshTokenId, sessionId, "hashed-old-rt", future, null,
                null);
        Session session = new Session(sessionId, userId, "mobile", "d1", "127.0.0.1", "Mozilla", SessionStatus.ACTIVE,
                LocalDateTime.now().minusDays(1), LocalDateTime.now().minusHours(1), future, null);
        when(refreshTokenHasher.hash("old-raw-rt")).thenReturn("hashed-old-rt");
        when(refreshTokenRepository.findActiveByTokenHash("hashed-old-rt")).thenReturn(Optional.of(oldRefreshToken));
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(identifierGenerator.generate()).thenReturn("new-rt-id");
        when(refreshTokenGenerator.generate()).thenReturn("new-raw-rt");
        when(refreshTokenHasher.hash("new-raw-rt")).thenReturn("hashed-new-rt");
        when(authTokenPolicy.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));
        when(authTokenPolicy.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(30));
        when(tokenCodec.issue(any(AccessToken.class))).thenReturn("new-jwt");

        AuthTokenResult result = service.refresh(command);

        TestIo.input("refreshToken", "old-raw-rt");
        TestIo.output("accessToken", result.getAccessToken());
        TestIo.output("refreshToken", result.getRefreshToken());
        assertNotNull(result);
        assertEquals("new-jwt", result.getAccessToken());
        assertEquals("new-raw-rt", result.getRefreshToken());
        verify(refreshTokenHasher).hash("old-raw-rt");
        verify(refreshTokenRepository).findActiveByTokenHash("hashed-old-rt");
        verify(refreshTokenRepository).revokeById(oldRefreshTokenId);
        verify(sessionRepository).save(any(Session.class));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void logoutRevokesSessionAndRefreshTokens() {
        LogoutCommand command = new LogoutCommand("sid1");
        service.logout(command);
        TestIo.input("sessionId", "sid1");
        TestIo.output("revoked", true);
        verify(sessionRepository).revokeById(new SessionId("sid1"));
        verify(refreshTokenRepository).revokeBySessionId(new SessionId("sid1"));
    }

    @Test
    void logoutAllRevokesAllSessionsAndTokens() {
        LogoutAllCommand command = new LogoutAllCommand("u1");
        UserId userId = new UserId("u1");
        SessionId sessionId1 = new SessionId("sid1");
        SessionId sessionId2 = new SessionId("sid2");
        Session session1 = new Session(sessionId1, userId, "mobile", "d1", "ip", "ua", SessionStatus.ACTIVE,
                LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
        Session session2 = new Session(sessionId2, userId, "desktop", "d2", "ip2", "ua2", SessionStatus.ACTIVE,
                LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
        when(sessionRepository.findActiveByUserId(userId)).thenReturn(java.util.List.of(session1, session2));
        service.logoutAll(command);
        TestIo.input("userId", "u1");
        TestIo.input("sessionCount", 2);
        TestIo.output("revokedAll", true);
        verify(sessionRepository).findActiveByUserId(userId);
        verify(refreshTokenRepository).revokeBySessionId(sessionId1);
        verify(refreshTokenRepository).revokeBySessionId(sessionId2);
        verify(sessionRepository).revokeByUserId(userId);
    }

    @Test
    void getAuthenticationInfoReturnsCorrectData() {
        GetAuthenticationInfoCommand command = new GetAuthenticationInfoCommand("jwt-token");
        SessionId sessionId = new SessionId("sid1");
        UserId userId = new UserId("u1");
        Set<RoleId> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleId("r1"));
        User user = new User(userId, "testuser", mock(Password.class), "t@t.com", "123", roleIds, UserStatus.ACTIVE);
        AccessToken payload = new AccessToken("u1", "sid1", "testuser", LocalDateTime.now(),
                LocalDateTime.now().plusMinutes(30));
        Session session = new Session(sessionId, userId, "mobile", "d1", "127.0.0.1", "Mozilla", SessionStatus.ACTIVE,
                LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
        when(tokenCodec.decode("jwt-token")).thenReturn(payload);
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        Set<PermissionId> permIds = new LinkedHashSet<>();
        permIds.add(new PermissionId("p1"));
        when(authQueryRepository.findPermissionIdsByUserId(userId)).thenReturn(permIds);
        Set<ResourceId> resIds = new LinkedHashSet<>();
        resIds.add(new ResourceId("res1"));
        when(authQueryRepository.findResourceIdsByUserId(userId)).thenReturn(resIds);

        AuthenticationInfoResult result = service.getAuthenticationInfo(command);

        TestIo.input("accessToken", "jwt-token");
        TestIo.output("userId", result.getUserId());
        TestIo.output("username", result.getUsername());
        TestIo.output("sessionId", result.getSessionId());
        TestIo.output("roleIds", result.getRoleIds());
        TestIo.output("permissionIds", result.getPermissionIds());
        TestIo.output("resourceIds", result.getResourceIds());
        assertNotNull(result);
        assertEquals("u1", result.getUserId());
        assertEquals("testuser", result.getUsername());
        assertEquals("sid1", result.getSessionId());
        assertTrue(result.getRoleIds().contains("r1"));
        assertTrue(result.getPermissionIds().contains("p1"));
        assertTrue(result.getResourceIds().contains("res1"));
        verify(tokenCodec).decode("jwt-token");
        verify(sessionRepository).findById(sessionId);
        verify(userRepository).findById(userId);
        verify(authDomainService).ensureUserActive(user);
        verify(authQueryRepository).findPermissionIdsByUserId(userId);
        verify(authQueryRepository).findResourceIdsByUserId(userId);
    }

    @Test
    void loginCapsTokenExpiryAtSystemSessionTtl() {
        LoginCommand command = new LoginCommand("testuser", "password", "mobile", "d1", "127.0.0.1", "Mozilla/5.0");
        UserId userId = new UserId("u1");
        Set<RoleId> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleId("r1"));
        User user = new User(userId, "testuser", mock(Password.class), "t@t.com", "123", roleIds, UserStatus.ACTIVE);
        when(userRepository.findByUsernameOrId("testuser")).thenReturn(Optional.of(user));
        when(authDomainService.authenticate(any(), anyString(), any(), anyInt(), any(Duration.class),
                any(LocalDateTime.class))).thenReturn(user);
        when(identifierGenerator.generate()).thenReturn("sid1", "rtid1");
        when(refreshTokenGenerator.generate()).thenReturn("raw-rt");
        when(refreshTokenHasher.hash("raw-rt")).thenReturn("hashed-rt");
        when(authTokenPolicy.getSessionTtl()).thenReturn(Duration.ofDays(30));
        when(authTokenPolicy.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));
        when(authTokenPolicy.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(30));
        when(tokenCodec.issue(any(AccessToken.class))).thenReturn("jwt-token");

        SettingResult sessionTtlSetting = new SettingResult("sett-auth-session-ttl", "auth.security.sessionTtl",
                "认证过期时间", "会话有效期（分钟）", SettingType.NUMBER, null, null, true, 1, List.of(), "SYSTEM", "SYSTEM",
                LocalDateTime.now(), LocalDateTime.now(), "5");
        when(settingValueService.getSystemSetting("auth.security.sessionTtl")).thenReturn(sessionTtlSetting);

        LocalDateTime before = LocalDateTime.now();
        AuthTokenResult result = service.login(command);

        TestIo.input("systemSessionTtlMinutes", 5);
        TestIo.input("configuredAccessTokenTtlMinutes", 30);
        TestIo.input("configuredRefreshTokenTtlMinutes", 10080);
        TestIo.output("accessTokenExpiresAt", result.getAccessTokenExpiresAt().toString());
        TestIo.output("refreshTokenExpiresAt", result.getRefreshTokenExpiresAt().toString());
        assertNotNull(result);
        LocalDateTime accessExpiryLimit = before.plusMinutes(5);
        assertFalse(result.getAccessTokenExpiresAt().isAfter(accessExpiryLimit.plusSeconds(2)),
                "access token 不得晚于系统 sessionTtl");
        assertFalse(result.getAccessTokenExpiresAt().isEqual(before.plusMinutes(30)), "access token 到期时间不应是配置的 30 分钟");
        LocalDateTime refreshExpiryLimit = before.plusMinutes(5);
        assertFalse(result.getRefreshTokenExpiresAt().isAfter(refreshExpiryLimit.plusSeconds(2)),
                "refresh token 不得晚于系统 sessionTtl");
        assertFalse(result.getRefreshTokenExpiresAt().isEqual(before.plusDays(7)), "refresh token 到期时间不应是配置的 7 天");
    }

}
