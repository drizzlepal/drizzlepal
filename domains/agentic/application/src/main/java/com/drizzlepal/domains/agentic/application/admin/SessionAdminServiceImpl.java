package com.drizzlepal.domains.agentic.application.admin;

import com.drizzlepal.domains.agentic.application.admin.command.CreateSessionCommand;
import com.drizzlepal.domains.agentic.application.admin.command.SendMessageCommand;
import com.drizzlepal.domains.agentic.application.admin.command.UpdateSessionCommand;
import com.drizzlepal.domains.agentic.application.admin.result.MessagePageResult;
import com.drizzlepal.domains.agentic.application.admin.result.MessageResult;
import com.drizzlepal.domains.agentic.application.admin.result.SessionDetailResult;
import com.drizzlepal.domains.agentic.application.admin.result.SessionPageResult;
import com.drizzlepal.domains.agentic.application.admin.result.SessionResult;
import com.drizzlepal.domains.agentic.application.authorization.AgenticAuthorizationPort;
import com.drizzlepal.domains.agentic.domain.exception.SessionNotFoundException;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessage;
import com.drizzlepal.domains.agentic.domain.model.aggregate.Session;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepository;
import com.drizzlepal.domains.agentic.domain.repository.SessionRepository;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** 会话管理服务实现。 */
public class SessionAdminServiceImpl extends AbstractApplicationService implements SessionAdminService {

    private final SessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final AgenticAuthorizationPort authorizationPort;
    private final DomainLogger domainLogger;

    /**
     * 构造会话管理服务。
     */
    public SessionAdminServiceImpl(SessionRepository sessionRepository,
                                   ChatMessageRepository messageRepository,
                                   AgenticAuthorizationPort authorizationPort,
                                   DomainLogger domainLogger) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.authorizationPort = authorizationPort;
        this.domainLogger = domainLogger;
    }

    @Override
    public SessionResult create(CreateSessionCommand command, String operatorId) {
        authorizationPort.ensureResourceGranted(operatorId, "api.agentic.sessions.create");

        Session session = Session.create(
                command.getTitle(),
                new ProviderId(UUID.fromString(command.getProviderId())),
                command.getModel(),
                command.getUserId()
        );
        sessionRepository.save(session);
        domainLogger.operation("创建会话 sessionId={} title={}", session.getId().getValue(), command.getTitle());
        return toResult(session);
    }

    @Override
    public SessionDetailResult findById(String id, String userId) {
        SessionId sessionId = new SessionId(UUID.fromString(id));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        List<ChatMessage> messages = messageRepository.findBySessionId(sessionId);
        return toDetailResult(session, messages);
    }

    @Override
    public SessionPageResult pageByUserId(String userId, int page, int size, String status) {
        List<Session> sessions = sessionRepository.findByUserId(userId);

        if (status != null && !status.trim().isEmpty()) {
            sessions = sessions.stream()
                    .filter(s -> status.equalsIgnoreCase(s.getStatus().name()))
                    .collect(Collectors.toList());
        }

        long total = sessions.size();
        int start = (page - 1) * size;
        int end = Math.min(start + size, sessions.size());
        List<Session> pageSessions = sessions.subList(start, end);

        List<SessionResult> records = pageSessions.stream()
                .map(this::toResult)
                .collect(Collectors.toList());

        return new SessionPageResult(records, total, page, size);
    }

    @Override
    public SessionResult update(UpdateSessionCommand command, String userId) {
        SessionId sessionId = new SessionId(UUID.fromString(command.getId()));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        if (command.getTitle() != null) {
            session.updateTitle(command.getTitle());
        }
        if (command.getModel() != null) {
            session.updateModel(command.getModel());
        }

        sessionRepository.save(session);
        return toResult(session);
    }

    @Override
    public void archive(String id, String userId) {
        SessionId sessionId = new SessionId(UUID.fromString(id));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        session.archive();
        sessionRepository.save(session);
    }

    @Override
    public void restore(String id, String userId) {
        SessionId sessionId = new SessionId(UUID.fromString(id));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        session.restore();
        sessionRepository.save(session);
    }

    @Override
    public void delete(String id, String userId) {
        SessionId sessionId = new SessionId(UUID.fromString(id));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        session.delete();
        sessionRepository.save(session);
    }

    @Override
    public MessageResult sendMessage(SendMessageCommand command, String userId) {
        SessionId sessionId = new SessionId(UUID.fromString(command.getSessionId()));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        if (!session.isActive()) {
            throw new IllegalStateException("会话已归档或删除，无法发送消息");
        }

        ChatMessage userMessage = session.addUserMessage(command.getContent());
        messageRepository.save(userMessage);
        sessionRepository.save(session);

        ChatMessage assistantMessage = session.addAssistantMessage(
                "(对话后端尚未接入)", null
        );
        messageRepository.save(assistantMessage);
        sessionRepository.save(session);

        return toMessageResult(assistantMessage);
    }

    @Override
    public MessagePageResult getMessages(String sessionIdStr, String userId, int page, int size) {
        SessionId sessionId = new SessionId(UUID.fromString(sessionIdStr));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        List<ChatMessage> allMessages = messageRepository.findBySessionId(sessionId);

        List<ChatMessage> reversed = allMessages.stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .collect(Collectors.toList());

        long total = reversed.size();
        int start = (page - 1) * size;
        int end = Math.min(start + size, reversed.size());
        List<ChatMessage> pageMessages = reversed.subList(start, end);

        List<MessageResult> records = pageMessages.stream()
                .map(this::toMessageResult)
                .collect(Collectors.toList());

        return new MessagePageResult(records, total, page, size);
    }

    private SessionResult toResult(Session session) {
        return new SessionResult(
                session.getId().getValue().toString(),
                session.getTitle(),
                session.getProviderId().getValue().toString(),
                session.getModel(),
                session.getUserId(),
                session.getStatus().name(),
                session.getMessageCount(),
                session.getCreatedBy(),
                session.getCreatedAt(),
                session.getUpdatedBy(),
                session.getUpdatedAt(),
                session.getDeletedBy(),
                session.getDeletedAt(),
                null
        );
    }

    private SessionDetailResult toDetailResult(Session session, List<ChatMessage> messages) {
        SessionDetailResult result = new SessionDetailResult();
        result.setId(session.getId().getValue().toString());
        result.setTitle(session.getTitle());
        result.setProviderId(session.getProviderId().getValue().toString());
        result.setModel(session.getModel());
        result.setUserId(session.getUserId());
        result.setStatus(session.getStatus().name());
        result.setMessageCount(session.getMessageCount());
        result.setCreatedBy(session.getCreatedBy());
        result.setUpdatedBy(session.getUpdatedBy());
        result.setCreatedAt(session.getCreatedAt() != null ? session.getCreatedAt().toString() : null);
        result.setUpdatedAt(session.getUpdatedAt() != null ? session.getUpdatedAt().toString() : null);
        result.setMessages(messages.stream().map(this::toMessageResult).collect(Collectors.toList()));
        return result;
    }

    private MessageResult toMessageResult(ChatMessage message) {
        return new MessageResult(
                message.getId().getValue().toString(),
                message.getSessionId().getValue().toString(),
                message.getRole().name(),
                message.getContent(),
                message.getTokens(),
                message.getMetadata(),
                message.getCreatedBy(),
                message.getCreatedAt()
        );
    }
}
