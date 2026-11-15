package com.drizzlepal.domains.auth.infrastructure.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.util.LinkedHashSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.infrastructure.TestAuthInfrastructureApplication;
import com.drizzlepal.domains.auth.application.dto.AuthTokenAppDto;
import com.drizzlepal.domains.auth.application.dto.LoginAppDto;
import com.drizzlepal.domains.auth.application.dto.ProfileAppDto;
import com.drizzlepal.domains.auth.application.dto.SessionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateProfileAppDto;
import com.drizzlepal.domains.auth.application.service.AuthAppService;
import com.drizzlepal.domains.auth.application.service.ProfileAppService;
import com.drizzlepal.domains.auth.application.exception.InvalidOperationAppException;
import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.InvalidProfileExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;

/**
 * 个人中心应用服务集成测试：资料查询/更新、改密吊销其他会话、会话列表与踢出、头像上传。
 */
@SpringBootTest(classes = TestAuthInfrastructureApplication.class)
class ProfileApplicationServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ProfileAppService profileAppService;

    @Autowired
    private AuthAppService authAppService;

    @Autowired
    private UserRepositoryDomainRepository userRepository;

    @Autowired
    private PasswordEncoderDomainPort passwordEncoder;

    /** 建立独立测试用户并返回聚合。 */
    private UserDomainAggregate seedUser() {
        long now = System.nanoTime();
        UserDomainAggregate user = new UserDomainAggregate(new UserIdDomainValueObj("profile-" + now),
                "profile-" + now, PasswordDomainValueObj.fromPlainText("OldPass@123", passwordEncoder),
                "profile-test@example.com", "13900139000", new LinkedHashSet<>(), UserStatusDomainEnum.ACTIVE);
        return userRepository.save(user);
    }

    /** 用指定设备登录并返回令牌结果（会话）。 */
    private AuthTokenAppDto login(String username, String deviceType) {
        return authAppService.login(new LoginAppDto(username, "OldPass@123", deviceType, "dev-" + deviceType,
                "127.0.0.1", "profile-int-test-agent"));
    }

    @Test
    void getProfile_shouldReturnSeededFields() {
        UserDomainAggregate user = seedUser();

        ProfileAppDto profile = profileAppService.getProfile(user.getId().getValue());

        TestIo.input("userId", user.getId().getValue());
        TestIo.output("username", profile.getUsername());
        TestIo.output("nickname", profile.getNickname());
        TestIo.output("email", profile.getEmail());
        TestIo.output("createdAt", profile.getCreatedAt());
        assertEquals(user.getUsername(), profile.getUsername());
        assertNull(profile.getNickname());
        assertEquals("profile-test@example.com", profile.getEmail());
        assertNotNull(profile.getCreatedAt());
    }

    @Test
    void updateProfile_shouldPersistAndNormalize() {
        UserDomainAggregate user = seedUser();

        ProfileAppDto updated = profileAppService.updateProfile(user.getId().getValue(),
                new UpdateProfileAppDto("  张三  ", "new@example.com", "  ", " 喜欢写代码 "));

        TestIo.input("userId", user.getId().getValue());
        TestIo.input("nickname", "张三");
        TestIo.output("nickname", updated.getNickname());
        TestIo.output("bio", updated.getBio());
        TestIo.output("mobile", updated.getMobile());
        assertEquals("张三", updated.getNickname());
        assertEquals("喜欢写代码", updated.getBio());
        assertNull(updated.getMobile());
        // 持久化生效
        ProfileAppDto reread = profileAppService.getProfile(user.getId().getValue());
        assertEquals("张三", reread.getNickname());
    }

    @Test
    void updateProfile_shouldRejectOverlongBio() {
        UserDomainAggregate user = seedUser();

        TestIo.input("userId", user.getId().getValue());
        TestIo.output("rejected", true);
        assertThrows(InvalidProfileExceptionDomainException.class,
                () -> profileAppService.updateProfile(user.getId().getValue(),
                        new UpdateProfileAppDto("nick", null, null, "x".repeat(501))));
    }

    @Test
    void changePassword_shouldRevokeOtherSessionsOnly() {
        UserDomainAggregate user = seedUser();
        AuthTokenAppDto webSession = login(user.getUsername(), "WEB");
        AuthTokenAppDto appSession = login(user.getUsername(), "APP");
        assertEquals(2, profileAppService.listSessions(webSession.getUserId(), webSession.getSessionId()).size());

        profileAppService.changePassword(user.getId().getValue(), webSession.getSessionId(), "OldPass@123",
                "NewPass@456");

        TestIo.input("userId", user.getId().getValue());
        TestIo.input("oldPassword", "OldPass@123");
        TestIo.input("newPassword", "NewPass@456");
        TestIo.output("remainingSessions", profileAppService
                .listSessions(webSession.getUserId(), webSession.getSessionId()).size());
        // 当前会话保留，其他会话被吊销
        assertEquals(1, profileAppService.listSessions(user.getId().getValue(), webSession.getSessionId()).size());
        assertTrue(profileAppService.listSessions(user.getId().getValue(), webSession.getSessionId()).get(0)
                .isCurrent());
        // 旧密码登录失败、新密码登录成功
        assertThrows(AuthenticationFailedExceptionDomainException.class, () -> login(user.getUsername(), "WEB"));
        AuthTokenAppDto reLogin = authAppService.login(new LoginAppDto(user.getUsername(), "NewPass@456", "WEB", null,
                "127.0.0.1", "profile-int-test-agent"));
        assertNotNull(reLogin.getAccessToken());
    }

    @Test
    void revokeSession_shouldRejectCurrentAndForeign() {
        UserDomainAggregate user = seedUser();
        AuthTokenAppDto webSession = login(user.getUsername(), "WEB");
        AuthTokenAppDto appSession = login(user.getUsername(), "APP");
        SessionAppDto appSessionDto = profileAppService
                .listSessions(user.getId().getValue(), webSession.getSessionId()).stream()
                .filter(session -> !session.isCurrent()).findFirst().orElseThrow();

        // 不能吊销当前会话
        assertThrows(InvalidOperationAppException.class, () -> profileAppService.revokeSession(user.getId().getValue(),
                webSession.getSessionId(), webSession.getSessionId()));
        // 能吊销其他会话
        profileAppService.revokeSession(user.getId().getValue(), webSession.getSessionId(),
                appSessionDto.getSessionId());

        TestIo.input("userId", user.getId().getValue());
        TestIo.output("revokedSessionId", appSessionDto.getSessionId());
        TestIo.output("remainingSessions",
                profileAppService.listSessions(user.getId().getValue(), webSession.getSessionId()).size());
        assertEquals(1, profileAppService.listSessions(user.getId().getValue(), webSession.getSessionId()).size());
        assertFalse(appSessionDto.isCurrent());
    }

    @Test
    void updateAvatar_shouldReturnFakeStorageUrl() {
        UserDomainAggregate user = seedUser();

        ProfileAppDto updated = profileAppService.updateAvatar(user.getId().getValue(), "avatar.png", "image/png",
                new ByteArrayInputStream(new byte[] { 1, 2, 3 }), 3);

        TestIo.input("userId", user.getId().getValue());
        TestIo.output("avatarUrl", updated.getAvatarUrl());
        assertTrue(updated.getAvatarUrl().contains(user.getId().getValue()));
    }

}
