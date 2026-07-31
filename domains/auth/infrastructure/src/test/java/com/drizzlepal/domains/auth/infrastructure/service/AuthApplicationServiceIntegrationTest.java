package com.drizzlepal.domains.auth.infrastructure.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.drizzlepal.domains.auth.application.model.AccessTokenPayload;
import com.drizzlepal.domains.auth.application.port.AccessTokenCodec;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.command.LoginCommand;
import com.drizzlepal.domains.auth.application.service.command.LogoutCommand;
import com.drizzlepal.domains.auth.application.service.command.RefreshAccessTokenCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthTokenResult;
import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenException;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.auth.infrastructure.TestAuthInfrastructureApplication;

@SpringBootTest(classes = TestAuthInfrastructureApplication.class)
@Testcontainers(disabledWithoutDocker = true)
class AuthApplicationServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15").withDatabaseName("test")
            .withUsername("test").withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("liquibase.enabled", () -> "true");
        registry.add("spring.liquibase.change-log", () -> "classpath:/db/changelog/db.changelog-master.xml");
        registry.add("drizzlepal.auth.tokenStore.provider", () -> "DB");
    }

    @Autowired
    private AuthApplicationService authApplicationService;

    @Autowired
    private AccessTokenCodec accessTokenCodec;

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
    void login_shouldIssueValidAccessToken() {
        LoginCommand command = new LoginCommand(username, rawPassword, "WEB", null, "127.0.0.1", "test-agent");

        AuthTokenResult result = authApplicationService.login(command);

        AccessTokenPayload payload = accessTokenCodec.decode(result.getAccessToken());
        assertEquals(testUser.getId().getValue(), payload.getUserId());
        assertEquals(result.getSessionId(), payload.getSessionId());
        assertEquals(username, payload.getUsername());
        assertNotNull(payload.getIssuedAt());
        assertNotNull(payload.getExpiresAt());
    }

    @Test
    void login_shouldFailWithIncorrectPassword() {
        LoginCommand command = new LoginCommand(username, "WrongPass!", "WEB", null, "127.0.0.1", "test-agent");

        assertThrows(RuntimeException.class, () -> authApplicationService.login(command));
    }

    @Test
    void refresh_shouldReturnNewTokenPair() throws Exception {
        LoginCommand loginCommand = new LoginCommand(username, rawPassword, "WEB", null, "127.0.0.1", "test-agent");
        AuthTokenResult loginResult = authApplicationService.login(loginCommand);

        Thread.sleep(1500);
        RefreshAccessTokenCommand refreshCommand = new RefreshAccessTokenCommand(loginResult.getRefreshToken());
        AuthTokenResult refreshResult = authApplicationService.refresh(refreshCommand);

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
        assertThrows(InvalidRefreshTokenException.class, () -> authApplicationService.refresh(refreshCommand));
    }

    @Test
    void loginAfterLogout_shouldCreateNewSession() {
        LoginCommand loginCommand = new LoginCommand(username, rawPassword, "WEB", null, "127.0.0.1", "test-agent");
        AuthTokenResult firstLogin = authApplicationService.login(loginCommand);

        LogoutCommand logoutCommand = new LogoutCommand(firstLogin.getSessionId());
        authApplicationService.logout(logoutCommand);

        AuthTokenResult secondLogin = authApplicationService.login(loginCommand);

        assertNotNull(secondLogin);
        assertNotEquals(firstLogin.getSessionId(), secondLogin.getSessionId());
        assertNotEquals(firstLogin.getAccessToken(), secondLogin.getAccessToken());
        assertNotEquals(firstLogin.getRefreshToken(), secondLogin.getRefreshToken());
    }

}
