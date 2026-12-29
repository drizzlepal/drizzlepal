package com.drizzlepal.domains.auth.application.service;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.ProfileAppDto;
import com.drizzlepal.domains.auth.application.dto.SessionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateProfileAppDto;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.exception.InvalidOperationAppException;
import com.drizzlepal.domains.auth.domain.exception.InvalidPasswordExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.AvatarStorageDomainPort;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProfileAppServiceImplTest {

    private UserRepositoryDomainRepository userRepository;
    private SessionRepositoryDomainRepository sessionRepository;
    private PasswordEncoderDomainPort passwordEncoder;
    private AvatarStorageDomainPort avatarStorage;
    private ProfileAppServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepositoryDomainRepository.class);
        sessionRepository = mock(SessionRepositoryDomainRepository.class);
        passwordEncoder = mock(PasswordEncoderDomainPort.class);
        avatarStorage = mock(AvatarStorageDomainPort.class);
        service = new ProfileAppServiceImpl(userRepository, sessionRepository, passwordEncoder, avatarStorage,
                mock(DomainLogger.class));
    }

    private UserDomainAggregate existingUser(String id) {
        return new UserDomainAggregate(new UserIdDomainValueObj(id), "testuser",
                new com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj("hashed"),
                "old@t.com", "111", new LinkedHashSet<>(), UserStatusDomainEnum.ACTIVE);
    }

    private SessionDomainAggregate session(String id, String userId, LocalDateTime lastAccessAt) {
        return new SessionDomainAggregate(new SessionIdDomainValueObj(id), new UserIdDomainValueObj(userId), "WEB",
                "device-" + id, "127.0.0.1", "ua", SessionStatusDomainValueObj.ACTIVE,
                LocalDateTime.of(2026, 12, 29, 8, 0), lastAccessAt, LocalDateTime.of(2026, 12, 30, 8, 0), null);
    }

    @Test
    void getProfileReturnsUserFields() {
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(existingUser("u1")));

        ProfileAppDto result = service.getProfile("u1");

        TestIo.input("userId", "u1");
        TestIo.output("username", result.getUsername());
        TestIo.output("email", result.getEmail());
        assertEquals("u1", result.getUserId());
        assertEquals("testuser", result.getUsername());
        assertEquals("old@t.com", result.getEmail());
    }

    @Test
    void getProfileThrowsWhenUserMissing() {
        when(userRepository.findById(any(UserIdDomainValueObj.class))).thenReturn(Optional.empty());

        TestIo.input("userId", "nobody");
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class, () -> service.getProfile("nobody"));
    }

    @Test
    void updateProfileSavesAndReturnsResult() {
        UserDomainAggregate user = existingUser("u1");
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        when(userRepository.save(any(UserDomainAggregate.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileAppDto result = service.updateProfile("u1",
                new UpdateProfileAppDto("nick-1", "new@t.com", "138", "bio-1"));

        TestIo.input("userId", "u1");
        TestIo.input("nickname", "nick-1");
        TestIo.output("nickname", result.getNickname());
        TestIo.output("email", result.getEmail());
        TestIo.output("mobile", result.getMobile());
        TestIo.output("bio", result.getBio());
        assertEquals("nick-1", result.getNickname());
        assertEquals("new@t.com", result.getEmail());
        assertEquals("138", result.getMobile());
        assertEquals("bio-1", result.getBio());
        verify(userRepository).save(any(UserDomainAggregate.class));
    }

    @Test
    void changePasswordRevokesOtherSessionsOnly() {
        UserDomainAggregate user = existingUser("u1");
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old-pwd", "hashed")).thenReturn(true);
        when(passwordEncoder.encode("new-pwd")).thenReturn("new-hash");
        SessionDomainAggregate current = session("s-current", "u1", LocalDateTime.of(2026, 12, 29, 10, 0));
        SessionDomainAggregate other = session("s-other", "u1", LocalDateTime.of(2026, 12, 28, 10, 0));
        when(sessionRepository.findActiveByUserId(new UserIdDomainValueObj("u1")))
                .thenReturn(new java.util.ArrayList<>(List.of(current, other)));

        service.changePassword("u1", "s-current", "old-pwd", "new-pwd");

        TestIo.input("userId", "u1");
        TestIo.input("currentSessionId", "s-current");
        TestIo.output("savedNewPassword", true);
        verify(userRepository).save(any(UserDomainAggregate.class));
        verify(sessionRepository).revokeById(new SessionIdDomainValueObj("s-other"));
        verify(sessionRepository, never()).revokeById(new SessionIdDomainValueObj("s-current"));
    }

    @Test
    void changePasswordRejectsWrongOldPassword() {
        UserDomainAggregate user = existingUser("u1");
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-pwd", "hashed")).thenReturn(false);

        TestIo.input("oldPassword", "wrong-pwd");
        TestIo.output("exception", InvalidPasswordExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidPasswordExceptionDomainException.class,
                () -> service.changePassword("u1", "s-1", "wrong-pwd", "new-pwd"));
        verify(userRepository, never()).save(any(UserDomainAggregate.class));
    }

    @Test
    void listSessionsSortsRecentFirstAndNullsLast() {
        SessionDomainAggregate recent = session("s-recent", "u1", LocalDateTime.of(2026, 12, 29, 10, 0));
        SessionDomainAggregate stale = session("s-stale", "u1", null);
        when(sessionRepository.findActiveByUserId(new UserIdDomainValueObj("u1"))).thenReturn(List.of(stale, recent));

        List<SessionAppDto> result = service.listSessions("u1", "s-recent");

        TestIo.input("userId", "u1");
        TestIo.input("currentSessionId", "s-recent");
        TestIo.output("sessionCount", result.size());
        TestIo.output("firstSessionId", result.get(0).getSessionId());
        TestIo.output("lastAccessOfStale", result.get(1).getLastAccessAt());
        assertEquals(2, result.size());
        assertEquals("s-recent", result.get(0).getSessionId());
        assertTrue(result.get(0).isCurrent());
        assertEquals("s-stale", result.get(1).getSessionId());
        assertNull(result.get(1).getLastAccessAt());
    }

    @Test
    void revokeSessionRejectsBlankId() {
        TestIo.input("sessionId", "  ");
        TestIo.output("exception", InvalidOperationAppException.class.getSimpleName());
        assertThrows(InvalidOperationAppException.class, () -> service.revokeSession("u1", "s-1", "  "));
    }

    @Test
    void revokeSessionRejectsCurrentSession() {
        TestIo.input("sessionId", "s-1");
        TestIo.output("exception", InvalidOperationAppException.class.getSimpleName());
        assertThrows(InvalidOperationAppException.class, () -> service.revokeSession("u1", "s-1", "s-1"));
    }

    @Test
    void revokeSessionRejectsForeignSession() {
        SessionDomainAggregate foreign = session("s-2", "someone-else", null);
        when(sessionRepository.findById(new SessionIdDomainValueObj("s-2"))).thenReturn(Optional.of(foreign));

        TestIo.input("sessionId", "s-2");
        TestIo.output("exception", InvalidOperationAppException.class.getSimpleName());
        assertThrows(InvalidOperationAppException.class, () -> service.revokeSession("u1", "s-1", "s-2"));
        verify(sessionRepository, never()).revokeById(any(SessionIdDomainValueObj.class));
    }

    @Test
    void revokeSessionRevokesOwnedSession() {
        SessionDomainAggregate owned = session("s-2", "u1", null);
        when(sessionRepository.findById(new SessionIdDomainValueObj("s-2"))).thenReturn(Optional.of(owned));

        service.revokeSession("u1", "s-1", "s-2");

        TestIo.input("sessionId", "s-2");
        TestIo.output("revoked", true);
        verify(sessionRepository).revokeById(new SessionIdDomainValueObj("s-2"));
    }

    @Test
    void updateAvatarStoresAndReturnsUrl() {
        UserDomainAggregate user = existingUser("u1");
        when(userRepository.findById(new UserIdDomainValueObj("u1"))).thenReturn(Optional.of(user));
        when(avatarStorage.upload(org.mockito.ArgumentMatchers.eq("u1"), org.mockito.ArgumentMatchers.eq("a.png"),
                org.mockito.ArgumentMatchers.eq("image/png"), any(java.io.InputStream.class),
                org.mockito.ArgumentMatchers.eq(3L)))
                .thenReturn("http://avatar.test/u1/a.png");
        when(userRepository.save(any(UserDomainAggregate.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileAppDto result = service.updateAvatar("u1", "a.png", "image/png",
                new ByteArrayInputStream("abc".getBytes()), 3L);

        TestIo.input("userId", "u1");
        TestIo.input("fileName", "a.png");
        TestIo.output("avatarUrl", result.getAvatarUrl());
        assertEquals("http://avatar.test/u1/a.png", result.getAvatarUrl());
        verify(userRepository).save(any(UserDomainAggregate.class));
    }

}
