package com.drizzlepal.domains.auth.infrastructure.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.command.LoginCommand;
import com.drizzlepal.domains.auth.application.service.command.LogoutCommand;
import com.drizzlepal.domains.auth.application.service.command.RefreshAccessTokenCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthTokenResult;
import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;
import com.drizzlepal.domains.auth.domain.exception.AccountLockedException;
import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenException;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.TestAuthInfrastructureApplication;
import com.drizzlepal.commons.test.TestIo;

@SpringBootTest(classes = TestAuthInfrastructureApplication.class)
@ActiveProfiles({ "integration", "microservice" })
class AuthApplicationServiceIntegrationTest extends AbstractIntegrationTest {

    private static final String SEEDED_ADMIN_ID = "super.admin.user";

    private static final String SEEDED_ADMIN_USERNAME = "admin";

    private static final String SEEDED_ADMIN_PASSWORD = "Admin@123456";

    @Autowired
    private AuthApplicationService authApplicationService;

    @Autowired
    private TokenCodec tokenCodec;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User testUser;
    private String rawPassword = "Pass123!";
    private String username;

    @BeforeEach
    void setUp() {
        long now = System.nanoTime();
        username = "testuser-" + now;
        testUser = new User(new UserId("user-" + now), username, Password.fromPlainText(rawPassword, passwordEncoder),
                "test@example.com", "13800138000", new LinkedHashSet<>(), UserStatus.ACTIVE);
        userRepository.save(testUser);
    }

    @Test
    void login_shouldReturnAuthTokenResult() {
        LoginCommand command = new LoginCommand(username, rawPassword, "WEB", null, "127.0.0.1", "test-agent");

        AuthTokenResult result = authApplicationService.login(command);

        TestIo.input("username", username);
        TestIo.input("rawPassword", rawPassword);
        TestIo.output("userId", result.getUserId());
        TestIo.output("sessionId", result.getSessionId());
        TestIo.output("hasAccessToken", result.getAccessToken() != null);
        TestIo.output("hasRefreshToken", result.getRefreshToken() != null);
        TestIo.output("accessTokenExpiresAt", result.getAccessTokenExpiresAt());
        TestIo.output("refreshTokenExpiresAt", result.getRefreshTokenExpiresAt());
        assertNotNull(result);
        assertEquals(testUser.getId().getValue(), result.getUserId());
        assertNotNull(result.getSessionId());
        assertNotNull(result.getAccessToken());
        assertNotNull(result.getRefreshToken());
        assertNotNull(result.getAccessTokenExpiresAt());
        assertTrue(result.getAccessTokenExpiresAt().isAfter(LocalDateTime.now()));
        assertNotNull(result.getRefreshTokenExpiresAt());
        assertTrue(result.getRefreshTokenExpiresAt().isAfter(LocalDateTime.now()));
    }

    @Test
    void login_shouldSupportUserIdAsIdentifier() {
        LoginCommand command = new LoginCommand(testUser.getId().getValue(), rawPassword, "WEB", null, "127.0.0.1",
                "test-agent");

        AuthTokenResult result = authApplicationService.login(command);

        TestIo.input("identifier", testUser.getId().getValue());
        TestIo.output("userId", result.getUserId());
        TestIo.output("sessionId", result.getSessionId());
        assertNotNull(result);
        assertEquals(testUser.getId().getValue(), result.getUserId());
        assertNotNull(result.getSessionId());
    }

    @Test
    void login_shouldIssueValidAccessToken() {
        LoginCommand command = new LoginCommand(username, rawPassword, "WEB", null, "127.0.0.1", "test-agent");

        AuthTokenResult result = authApplicationService.login(command);

        AccessToken payload = tokenCodec.decode(result.getAccessToken());
        TestIo.input("username", username);
        TestIo.output("payloadUserId", payload.getUserId());
        TestIo.output("payloadSessionId", payload.getSessionId());
        TestIo.output("payloadUsername", payload.getUsername());
        TestIo.output("issuedAt", payload.getIssuedAt());
        TestIo.output("expiresAt", payload.getExpiresAt());
        assertEquals(testUser.getId().getValue(), payload.getUserId());
        assertEquals(result.getSessionId(), payload.getSessionId());
        assertEquals(username, payload.getUsername());
        assertNotNull(payload.getIssuedAt());
        assertNotNull(payload.getExpiresAt());
    }

    @Test
    void login_shouldFailWithIncorrectPassword() {
        LoginCommand command = new LoginCommand(username, "WrongPass!", "WEB", null, "127.0.0.1", "test-agent");

        TestIo.input("username", username);
        TestIo.input("rawPassword", "WrongPass!");
        TestIo.output("exception", RuntimeException.class.getSimpleName());
        assertThrows(RuntimeException.class, () -> authApplicationService.login(command));
    }

    @Test
    void login_shouldLockAccountAfterMaxFailedAttempts() {
        int maxAttempts = 5;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            LoginCommand bad = new LoginCommand(username, "WrongPass!", "WEB", null, "127.0.0.1", "test-agent");
            TestIo.input("failedAttempt", attempt);
            assertThrows(RuntimeException.class, () -> authApplicationService.login(bad));
        }

        User persisted = userRepository.findById(testUser.getId()).orElseThrow();
        TestIo.output("failedLoginCountAfterAttempts", persisted.getFailedLoginCount());
        TestIo.output("lockedAfterAttempts", persisted.isLocked(LocalDateTime.now()));

        LoginCommand correct = new LoginCommand(username, rawPassword, "WEB", null, "127.0.0.1", "test-agent");
        TestIo.input("correctPasswordAfterLock", rawPassword);
        TestIo.output("exceptionAfterLock", AccountLockedException.class.getSimpleName());
        assertThrows(AccountLockedException.class, () -> authApplicationService.login(correct));
    }

    @Test
    void refresh_shouldReturnNewTokenPair() throws Exception {
        LoginCommand loginCommand = new LoginCommand(username, rawPassword, "WEB", null, "127.0.0.1", "test-agent");
        AuthTokenResult loginResult = authApplicationService.login(loginCommand);

        Thread.sleep(1500);
        RefreshAccessTokenCommand refreshCommand = new RefreshAccessTokenCommand(loginResult.getRefreshToken());
        AuthTokenResult refreshResult = authApplicationService.refresh(refreshCommand);

        TestIo.input("refreshToken", loginResult.getRefreshToken());
        TestIo.output("userId", refreshResult.getUserId());
        TestIo.output("hasAccessToken", refreshResult.getAccessToken() != null);
        TestIo.output("hasRefreshToken", refreshResult.getRefreshToken() != null);
        TestIo.output("accessTokenRotated", !loginResult.getAccessToken().equals(refreshResult.getAccessToken()));
        TestIo.output("refreshTokenRotated", !loginResult.getRefreshToken().equals(refreshResult.getRefreshToken()));
        assertNotNull(refreshResult);
        assertEquals(testUser.getId().getValue(), refreshResult.getUserId());
        assertNotNull(refreshResult.getAccessToken());
        assertNotNull(refreshResult.getRefreshToken());
        assertNotEquals(loginResult.getAccessToken(), refreshResult.getAccessToken());
        assertNotEquals(loginResult.getRefreshToken(), refreshResult.getRefreshToken());
    }

    @Test
    void logout_shouldRevokeSession() {
        LoginCommand loginCommand = new LoginCommand(username, rawPassword, "WEB", null, "127.0.0.1", "test-agent");
        AuthTokenResult loginResult = authApplicationService.login(loginCommand);

        LogoutCommand logoutCommand = new LogoutCommand(loginResult.getSessionId());
        authApplicationService.logout(logoutCommand);

        RefreshAccessTokenCommand refreshCommand = new RefreshAccessTokenCommand(loginResult.getRefreshToken());
        TestIo.input("sessionId", loginResult.getSessionId());
        TestIo.input("refreshToken", loginResult.getRefreshToken());
        TestIo.output("exception", InvalidRefreshTokenException.class.getSimpleName());
        assertThrows(InvalidRefreshTokenException.class, () -> authApplicationService.refresh(refreshCommand));
    }

    @Test
    void loginAfterLogout_shouldCreateNewSession() {
        LoginCommand loginCommand = new LoginCommand(username, rawPassword, "WEB", null, "127.0.0.1", "test-agent");
        AuthTokenResult firstLogin = authApplicationService.login(loginCommand);

        LogoutCommand logoutCommand = new LogoutCommand(firstLogin.getSessionId());
        authApplicationService.logout(logoutCommand);

        AuthTokenResult secondLogin = authApplicationService.login(loginCommand);

        TestIo.input("username", username);
        TestIo.output("firstSessionId", firstLogin.getSessionId());
        TestIo.output("secondSessionId", secondLogin.getSessionId());
        TestIo.output("sessionRotated", !firstLogin.getSessionId().equals(secondLogin.getSessionId()));
        TestIo.output("accessTokenRotated", !firstLogin.getAccessToken().equals(secondLogin.getAccessToken()));
        TestIo.output("refreshTokenRotated", !firstLogin.getRefreshToken().equals(secondLogin.getRefreshToken()));
        assertNotNull(secondLogin);
        assertNotEquals(firstLogin.getSessionId(), secondLogin.getSessionId());
        assertNotEquals(firstLogin.getAccessToken(), secondLogin.getAccessToken());
        assertNotEquals(firstLogin.getRefreshToken(), secondLogin.getRefreshToken());
    }

    @Test
    void seededSuperAdmin_shouldLoginAndReturnAuthorizationInfo() {
        LoginCommand loginCommand = new LoginCommand(SEEDED_ADMIN_USERNAME, SEEDED_ADMIN_PASSWORD, "WEB", null,
                "127.0.0.1", "seeded-admin-test-agent");

        AuthTokenResult loginResult = authApplicationService.login(loginCommand);
        AuthenticationInfoResult authenticationInfo = authApplicationService
                .getAuthenticationInfo(new GetAuthenticationInfoCommand(loginResult.getAccessToken()));

        TestIo.input("username", SEEDED_ADMIN_USERNAME);
        TestIo.input("rawPassword", SEEDED_ADMIN_PASSWORD);
        TestIo.output("userId", loginResult.getUserId());
        TestIo.output("sessionId", loginResult.getSessionId());
        TestIo.output("roleIds", authenticationInfo.getRoleIds());
        TestIo.output("permissionIds", authenticationInfo.getPermissionIds());
        TestIo.output("resourceIds", authenticationInfo.getResourceIds());
        assertEquals(SEEDED_ADMIN_ID, loginResult.getUserId());
        assertEquals(SEEDED_ADMIN_ID, authenticationInfo.getUserId());
        assertEquals(SEEDED_ADMIN_USERNAME, authenticationInfo.getUsername());
        assertEquals(loginResult.getSessionId(), authenticationInfo.getSessionId());
        assertEquals(Set.of("super.admin"), authenticationInfo.getRoleIds());
        assertEquals(Set.of("super.admin.permission"), authenticationInfo.getPermissionIds());
        // 159 = seed 后 super.admin 持有的全部资源（含 agentic sessions、tool 域、audit 日志、
        // system-backups、前端菜单资源与内容检索重建 api.admin.content.reindex）
        assertEquals(159, authenticationInfo.getResourceIds().size());
        assertTrue(authenticationInfo.getResourceIds().contains("api.admin.content.reindex"));
    }

}
