package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.domain.service.DomainService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.model.AuthTokenPolicyAppModel;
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
import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.IdentifierGeneratorDomainPort;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthApplicationServiceImplDomainServiceTest implements DomainService {

    private UserRepositoryDomainRepository userRepository;
    private SessionRepositoryDomainRepository sessionRepository;
    private RefreshTokenRepositoryDomainRepository refreshTokenRepository;
    private AuthQueryRepositoryDomainRepository authQueryRepository;
    private PasswordEncoderDomainPort passwordEncoder;
    private IdentifierGeneratorDomainPort identifierGenerator;
    private RefreshTokenGeneratorAppPort refreshTokenGenerator;
    private RefreshTokenHasherAppPort refreshTokenHasher;
    private TokenCodec tokenCodec;
    private AuthTokenPolicyAppModel authTokenPolicy;
    private AuthDomainAppService authDomainService;
    private SettingValueAppService settingValueService;
    private DomainLogger domainLogger;
    private AuthAppServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepositoryDomainRepository.class);
        sessionRepository = mock(SessionRepositoryDomainRepository.class);
        refreshTokenRepository = mock(RefreshTokenRepositoryDomainRepository.class);
        authQueryRepository = mock(AuthQueryRepositoryDomainRepository.class);
        passwordEncoder = mock(PasswordEncoderDomainPort.class);
        identifierGenerator = mock(IdentifierGeneratorDomainPort.class);
        refreshTokenGenerator = mock(RefreshTokenGeneratorAppPort.class);
        refreshTokenHasher = mock(RefreshTokenHasherAppPort.class);
        tokenCodec = mock(TokenCodec.class);
        authTokenPolicy = mock(AuthTokenPolicyAppModel.class);
        authDomainService = mock(AuthDomainAppService.class);
        settingValueService = mock(SettingValueAppService.class);
        domainLogger = mock(DomainLogger.class);
        service = new AuthAppServiceImpl(userRepository, sessionRepository, refreshTokenRepository, authQueryRepository,
                passwordEncoder, identifierGenerator, refreshTokenGenerator, refreshTokenHasher, tokenCodec,
                authTokenPolicy, authDomainService, settingValueService, domainLogger);
    }

    @Test
    void getAnonymousAuthenticationInfo_shouldResolveAnonymousGrants() {
        UserIdDomainValueObj anonymous = new UserIdDomainValueObj("anonymous.user");
        when(authQueryRepository.findRoleIdsByUserId(anonymous))
                .thenReturn(Set.of(new RoleIdDomainValueObj("anonymous"), new RoleIdDomainValueObj("guest")));
        when(authQueryRepository.findPermissionIdsByUserId(anonymous))
                .thenReturn(Set.of(new PermissionIdDomainValueObj("anonymous.permission")));
        when(authQueryRepository.findResourceIdsByUserId(anonymous))
                .thenReturn(Set.of(new ResourceIdDomainValueObj("api.content.public.read"),
                        new ResourceIdDomainValueObj("menu.contents")));

        AuthenticationInfoAppDto info = service.getAnonymousAuthenticationInfo();

        TestIo.input("userId", "anonymous.user");
        TestIo.output("resourceIds", info.getResourceIds());
        assertEquals("anonymous.user", info.getUserId());
        assertEquals("", info.getSessionId());
        assertEquals(Set.of("anonymous", "guest"), info.getRoleIds());
        assertEquals(Set.of("anonymous.permission"), info.getPermissionIds());
        assertEquals(Set.of("api.content.public.read", "menu.contents"), info.getResourceIds());
    }

    @Test
    void loginSuccess() {
        LoginAppDto command = new LoginAppDto("testuser", "password", "mobile", "d1", "127.0.0.1", "Mozilla/5.0");
        UserIdDomainValueObj userId = new UserIdDomainValueObj("u1");
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleIdDomainValueObj("r1"));
        UserDomainAggregate user = new UserDomainAggregate(userId, "testuser", mock(PasswordDomainValueObj.class),
                "t@t.com", "123", roleIds, UserStatusDomainEnum.ACTIVE);
        when(userRepository.findByUsernameOrId("testuser")).thenReturn(Optional.of(user));
        when(authDomainService.authenticate(any(), anyString(), any(), anyInt(), any(Duration.class),
                any(LocalDateTime.class), anyString(), anyString())).thenReturn(user);
        when(identifierGenerator.generate()).thenReturn("sid1", "rtid1");
        when(refreshTokenGenerator.generate()).thenReturn("raw-rt");
        when(refreshTokenHasher.hash("raw-rt")).thenReturn("hashed-rt");
        when(authTokenPolicy.getSessionTtl()).thenReturn(Duration.ofDays(30));
        when(authTokenPolicy.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));
        when(authTokenPolicy.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(30));
        when(tokenCodec.issue(any(AccessToken.class))).thenReturn("jwt-token");

        AuthTokenAppDto result = service.login(command);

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
                any(Duration.class), any(LocalDateTime.class), anyString(), anyString());
        verify(sessionRepository).save(any(SessionDomainAggregate.class));
        verify(refreshTokenRepository).save(any(RefreshTokenDomainAggregate.class));
    }

    @Test
    void loginSuccessWithUserId() {
        LoginAppDto command = new LoginAppDto("u1", "password", "mobile", "d1", "127.0.0.1", "Mozilla/5.0");
        UserIdDomainValueObj userId = new UserIdDomainValueObj("u1");
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleIdDomainValueObj("r1"));
        UserDomainAggregate user = new UserDomainAggregate(userId, "testuser", mock(PasswordDomainValueObj.class),
                "t@t.com", "123", roleIds, UserStatusDomainEnum.ACTIVE);
        when(userRepository.findByUsernameOrId("u1")).thenReturn(Optional.of(user));
        when(authDomainService.authenticate(any(), anyString(), any(), anyInt(), any(Duration.class),
                any(LocalDateTime.class), anyString(), anyString())).thenReturn(user);
        when(identifierGenerator.generate()).thenReturn("sid1", "rtid1");
        when(refreshTokenGenerator.generate()).thenReturn("raw-rt");
        when(refreshTokenHasher.hash("raw-rt")).thenReturn("hashed-rt");
        when(authTokenPolicy.getSessionTtl()).thenReturn(Duration.ofDays(30));
        when(authTokenPolicy.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));
        when(authTokenPolicy.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(30));
        when(tokenCodec.issue(any(AccessToken.class))).thenReturn("jwt-token");

        AuthTokenAppDto result = service.login(command);

        TestIo.input("identifier", "u1");
        TestIo.output("userId", result.getUserId());
        assertNotNull(result);
        assertEquals("u1", result.getUserId());
        verify(userRepository).findByUsernameOrId("u1");
    }

    @Test
    void refreshSuccess() {
        RefreshAccessTokenAppDto command = new RefreshAccessTokenAppDto("old-raw-rt");
        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj("sid1");
        RefreshTokenIdDomainValueObj oldRefreshTokenId = new RefreshTokenIdDomainValueObj("old-rt-id");
        UserIdDomainValueObj userId = new UserIdDomainValueObj("u1");
        UserDomainAggregate user = new UserDomainAggregate(userId, "testuser", mock(PasswordDomainValueObj.class),
                "t@t.com", "123", new LinkedHashSet<>(), UserStatusDomainEnum.ACTIVE);
        LocalDateTime future = LocalDateTime.now().plusDays(7);
        RefreshTokenDomainAggregate oldRefreshToken = new RefreshTokenDomainAggregate(oldRefreshTokenId, sessionId,
                "hashed-old-rt", future, null, null);
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "127.0.0.1",
                "Mozilla", SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now().minusDays(1),
                LocalDateTime.now().minusHours(1), future, null);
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

        AuthTokenAppDto result = service.refresh(command);

        TestIo.input("refreshToken", "old-raw-rt");
        TestIo.output("accessToken", result.getAccessToken());
        TestIo.output("refreshToken", result.getRefreshToken());
        assertNotNull(result);
        assertEquals("new-jwt", result.getAccessToken());
        assertEquals("new-raw-rt", result.getRefreshToken());
        verify(refreshTokenHasher).hash("old-raw-rt");
        verify(refreshTokenRepository).findActiveByTokenHash("hashed-old-rt");
        verify(refreshTokenRepository).revokeById(oldRefreshTokenId);
        verify(sessionRepository).save(any(SessionDomainAggregate.class));
        verify(refreshTokenRepository).save(any(RefreshTokenDomainAggregate.class));
    }

    @Test
    void logoutRevokesSessionAndRefreshTokens() {
        LogoutAppDto command = new LogoutAppDto("sid1");
        service.logout(command);
        TestIo.input("sessionId", "sid1");
        TestIo.output("revoked", true);
        verify(sessionRepository).revokeById(new SessionIdDomainValueObj("sid1"));
        verify(refreshTokenRepository).revokeBySessionId(new SessionIdDomainValueObj("sid1"));
    }

    @Test
    void logoutAllRevokesAllSessionsAndTokens() {
        LogoutAllAppDto command = new LogoutAllAppDto("u1");
        UserIdDomainValueObj userId = new UserIdDomainValueObj("u1");
        SessionIdDomainValueObj sessionId1 = new SessionIdDomainValueObj("sid1");
        SessionIdDomainValueObj sessionId2 = new SessionIdDomainValueObj("sid2");
        SessionDomainAggregate session1 = new SessionDomainAggregate(sessionId1, userId, "mobile", "d1", "ip", "ua",
                SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now(), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), null);
        SessionDomainAggregate session2 = new SessionDomainAggregate(sessionId2, userId, "desktop", "d2", "ip2", "ua2",
                SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now(), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), null);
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
        GetAuthenticationInfoAppDto command = new GetAuthenticationInfoAppDto("jwt-token");
        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj("sid1");
        UserIdDomainValueObj userId = new UserIdDomainValueObj("u1");
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleIdDomainValueObj("r1"));
        UserDomainAggregate user = new UserDomainAggregate(userId, "testuser", mock(PasswordDomainValueObj.class),
                "t@t.com", "123", roleIds, UserStatusDomainEnum.ACTIVE);
        AccessToken payload = new AccessToken("u1", "sid1", "testuser", LocalDateTime.now(),
                LocalDateTime.now().plusMinutes(30));
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "127.0.0.1",
                "Mozilla", SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now(), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), null);
        when(tokenCodec.decode("jwt-token")).thenReturn(payload);
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        Set<PermissionIdDomainValueObj> permIds = new LinkedHashSet<>();
        permIds.add(new PermissionIdDomainValueObj("p1"));
        when(authQueryRepository.findPermissionIdsByUserId(userId)).thenReturn(permIds);
        Set<ResourceIdDomainValueObj> resIds = new LinkedHashSet<>();
        resIds.add(new ResourceIdDomainValueObj("res1"));
        when(authQueryRepository.findResourceIdsByUserId(userId)).thenReturn(resIds);

        AuthenticationInfoAppDto result = service.getAuthenticationInfo(command);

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
        LoginAppDto command = new LoginAppDto("testuser", "password", "mobile", "d1", "127.0.0.1", "Mozilla/5.0");
        UserIdDomainValueObj userId = new UserIdDomainValueObj("u1");
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>();
        roleIds.add(new RoleIdDomainValueObj("r1"));
        UserDomainAggregate user = new UserDomainAggregate(userId, "testuser", mock(PasswordDomainValueObj.class),
                "t@t.com", "123", roleIds, UserStatusDomainEnum.ACTIVE);
        when(userRepository.findByUsernameOrId("testuser")).thenReturn(Optional.of(user));
        when(authDomainService.authenticate(any(), anyString(), any(), anyInt(), any(Duration.class),
                any(LocalDateTime.class), anyString(), anyString())).thenReturn(user);
        when(identifierGenerator.generate()).thenReturn("sid1", "rtid1");
        when(refreshTokenGenerator.generate()).thenReturn("raw-rt");
        when(refreshTokenHasher.hash("raw-rt")).thenReturn("hashed-rt");
        when(authTokenPolicy.getSessionTtl()).thenReturn(Duration.ofDays(30));
        when(authTokenPolicy.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));
        when(authTokenPolicy.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(30));
        when(tokenCodec.issue(any(AccessToken.class))).thenReturn("jwt-token");

        SettingAppDto sessionTtlSetting = new SettingAppDto("sett-auth-session-ttl", "auth.security.sessionTtl",
                "认证过期时间", "会话有效期（分钟）", SettingTypeDomainEnum.NUMBER, null, null, true, 1, List.of(), "SYSTEM", "SYSTEM",
                LocalDateTime.now(), LocalDateTime.now(), "5");
        when(settingValueService.getSystemSetting("auth.security.sessionTtl")).thenReturn(sessionTtlSetting);

        LocalDateTime before = LocalDateTime.now();
        AuthTokenAppDto result = service.login(command);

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
