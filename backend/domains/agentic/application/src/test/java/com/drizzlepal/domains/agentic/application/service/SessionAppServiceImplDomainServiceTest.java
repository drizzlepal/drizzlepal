package com.drizzlepal.domains.agentic.application.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.drizzlepal.domains.agentic.application.dto.CreateSessionAppDto;
import com.drizzlepal.domains.agentic.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.agentic.application.dto.MessageAppDto;
import com.drizzlepal.domains.agentic.application.dto.SendMessageAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionDetailAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionPageAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionAppDto;
import com.drizzlepal.domains.agentic.application.dto.UpdateSessionAppDto;
import com.drizzlepal.domains.agentic.application.port.AgenticAuthorizationAppPort;
import com.drizzlepal.domains.agentic.domain.exception.SessionNotFoundExceptionDomainException;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessageDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatusDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SessionAppServiceImplDomainServiceTest {

    @Test
    void shouldCreateSession() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        when(sessionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CreateSessionAppDto cmd = new CreateSessionAppDto("标题", "550e8400-e29b-41d4-a716-446655440000", "gpt-4", "user-1");
        TestIo.input("operatorId", "user-1");
        TestIo.output("title", service.create(cmd, "user-1").getTitle());
        assertEquals("标题", service.create(cmd, "user-1").getTitle());
    }

    @Test
    void shouldFindByIdAndThrowNotFoundOrNotOwned() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        when(sessionRepo.findById(any())).thenReturn(Optional.empty());
        TestIo.input("id", "s-1");
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.findById(sessionId, "user-1"));
        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        TestIo.input("userId", "user-2");
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.findById(sessionId, "user-2"));
        SessionDetailAppDto detail = service.findById(sessionId, "user-1");
        assertEquals("标题", detail.getTitle());
    }

    @Test
    void shouldPageByUserIdAndFilterStatus() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        SessionDomainAggregate s1 = SessionDomainAggregate.create("会话1",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")), "gpt-4", "user-1");
        SessionDomainAggregate s2 = SessionDomainAggregate.create("会话2",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")), "gpt-4", "user-1");
        s2.archive();
        when(sessionRepo.findByUserId("user-1")).thenReturn(List.of(s1, s2));
        TestIo.input("userId", "user-1");
        TestIo.output("totalAll", service.pageByUserId("user-1", 1, 10, null).getTotal());
        assertEquals(2, service.pageByUserId("user-1", 1, 10, null).getTotal());
        TestIo.output("totalArchived", service.pageByUserId("user-1", 1, 10, "ARCHIVED").getTotal());
        assertEquals(1, service.pageByUserId("user-1", 1, 10, "ARCHIVED").getTotal());
    }

    @Test
    void shouldUpdateAndArchiveRestoreDelete() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        when(sessionRepo.save(any())).thenReturn(session);
        UpdateSessionAppDto cmd = new UpdateSessionAppDto(sessionId, "新标题", "gpt-4");
        TestIo.input("id", sessionId);
        TestIo.output("title", service.update(cmd, "user-1").getTitle());
        assertEquals("新标题", service.update(cmd, "user-1").getTitle());
        service.archive(sessionId, "user-1");
        assertTrue(session.isArchived());
        service.restore(sessionId, "user-1");
        assertTrue(session.isActive());
        service.delete(sessionId, "user-1");
        assertTrue(session.isDeleted());
    }

    @Test
    void shouldSendMessageAndThrowNotActive() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        session.archive();
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        SendMessageAppDto cmd = new SendMessageAppDto(sessionId, "550e8400-e29b-41d4-a716-446655440000",
                "gpt-4", "你好", "user-1");
        TestIo.input("sessionId", sessionId);
        TestIo.output("exception", IllegalStateException.class.getSimpleName());
        assertThrows(IllegalStateException.class, () -> service.sendMessage(cmd, "user-1"));
        SessionDomainAggregate active = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        String sessionId2 = "550e8400-e29b-41d4-a716-446655440001";
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId2))))
                .thenReturn(Optional.of(active));
        when(messageRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(sessionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        SendMessageAppDto cmd2 = new SendMessageAppDto(sessionId2, "550e8400-e29b-41d4-a716-446655440000",
                "gpt-4", "你好", "user-1");
        MessageAppDto msg = service.sendMessage(cmd2, "user-1");
        assertNotNull(msg);
        assertEquals("(对话后端尚未接入)", msg.getContent());
    }

    @Test
    void shouldGetMessagesWithPagination() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        when(messageRepo.findBySessionId(any())).thenReturn(List.of());
        TestIo.input("sessionId", sessionId);
        TestIo.output("total", service.getMessages(sessionId, "user-1", 1, 10).getTotal());
        assertEquals(0, service.getMessages(sessionId, "user-1", 1, 10).getTotal());
    }

    @Test
    void shouldUpdateThrowWhenNotFoundOrNotOwned() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))))
                .thenReturn(Optional.empty());
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        UpdateSessionAppDto cmd = new UpdateSessionAppDto(sessionId, "新标题", "gpt-4");
        TestIo.input("id", sessionId);
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.update(cmd, "user-1"));

        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        TestIo.input("userId", "user-2");
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.update(cmd, "user-2"));
    }

    @Test
    void shouldUpdateWithNullTitleAndNullModel() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        when(sessionRepo.save(any())).thenReturn(session);
        UpdateSessionAppDto cmd = new UpdateSessionAppDto(sessionId, null, null);
        TestIo.input("id", sessionId);
        TestIo.output("title", service.update(cmd, "user-1").getTitle());
        assertEquals("标题", service.update(cmd, "user-1").getTitle());
    }

    @Test
    void shouldArchiveThrowWhenNotFoundOrNotOwned() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))))
                .thenReturn(Optional.empty());
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        TestIo.input("id", sessionId);
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.archive(sessionId, "user-1"));

        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        TestIo.input("userId", "user-2");
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.archive(sessionId, "user-2"));
    }

    @Test
    void shouldRestoreThrowWhenNotFoundOrNotOwned() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))))
                .thenReturn(Optional.empty());
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        TestIo.input("id", sessionId);
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.restore(sessionId, "user-1"));

        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        session.archive();
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        TestIo.input("userId", "user-2");
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.restore(sessionId, "user-2"));
    }

    @Test
    void shouldDeleteThrowWhenNotFoundOrNotOwned() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))))
                .thenReturn(Optional.empty());
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        TestIo.input("id", sessionId);
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.delete(sessionId, "user-1"));

        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        TestIo.input("userId", "user-2");
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.delete(sessionId, "user-2"));
    }

    @Test
    void shouldSendMessageThrowWhenNotFoundOrNotOwned() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))))
                .thenReturn(Optional.empty());
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        SendMessageAppDto cmd = new SendMessageAppDto(sessionId, "550e8400-e29b-41d4-a716-446655440000",
                "gpt-4", "你好", "user-1");
        TestIo.input("sessionId", sessionId);
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.sendMessage(cmd, "user-1"));

        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        TestIo.input("userId", "user-2");
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.sendMessage(cmd, "user-2"));
    }

    @Test
    void shouldGetMessagesThrowWhenNotFoundOrNotOwned() {
        SessionRepositoryDomainRepository sessionRepo = mock(SessionRepositoryDomainRepository.class);
        ChatMessageRepositoryDomainRepository messageRepo = mock(ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        SessionAppServiceImpl service = new SessionAppServiceImpl(sessionRepo, messageRepo, authz, logger);
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))))
                .thenReturn(Optional.empty());
        String sessionId = "550e8400-e29b-41d4-a716-446655440000";
        TestIo.input("sessionId", sessionId);
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.getMessages(sessionId, "user-1", 1, 10));

        SessionDomainAggregate session = SessionDomainAggregate.create("标题",
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "gpt-4", "user-1");
        when(sessionRepo.findById(new SessionIdDomainValueObj(UUID.fromString(sessionId))))
                .thenReturn(Optional.of(session));
        TestIo.input("userId", "user-2");
        TestIo.output("exception", SessionNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SessionNotFoundExceptionDomainException.class, () -> service.getMessages(sessionId, "user-2", 1, 10));
    }

}
