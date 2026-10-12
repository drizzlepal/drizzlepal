package com.drizzlepal.domains.agentic.application.admin;

import com.drizzlepal.domains.agentic.application.admin.command.CreateSessionCommand;
import com.drizzlepal.domains.agentic.application.admin.command.SendMessageCommand;
import com.drizzlepal.domains.agentic.application.admin.command.UpdateSessionCommand;
import com.drizzlepal.domains.agentic.application.admin.result.MessageResult;
import com.drizzlepal.domains.agentic.application.admin.result.MessagePageResult;
import com.drizzlepal.domains.agentic.application.admin.result.SessionDetailResult;
import com.drizzlepal.domains.agentic.application.admin.result.SessionPageResult;
import com.drizzlepal.domains.agentic.application.admin.result.SessionResult;
import com.drizzlepal.domains.agentic.application.authorization.AgenticAuthorizationPort;
import com.drizzlepal.domains.agentic.domain.exception.SessionNotFoundException;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessage;
import com.drizzlepal.domains.agentic.domain.model.aggregate.Session;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatus;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRole;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepository;
import com.drizzlepal.domains.agentic.domain.repository.SessionRepository;
import com.drizzlepal.domains.agentic.application.authorization.AgenticAuthorizationPort;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/** 会话管理服务实现。 */
public class SessionAdminServiceImpl extends AbstractApplicationService implements SessionAdminService {

    private final SessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final AgenticAuthorizationPort authorizationPort;
    private final DomainLogger domainLogger;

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
                new ProviderId(java.util.UUID.fromString(command.getProviderId())),
                command.getModel(),
                command.getUserId()
        );
        sessionRepository.save(session);
        domainLogger.operation("创建会话 sessionId={} title={}", session.getId().getValue(), command.getTitle());
        return toResult(session);
    }

    @Override
    public SessionDetailResult findById(String id, String userId) {
        // authorizationPort.ensureResourceGranted(userId, "api.agentic.sessions.detail");

        SessionId sessionId = new SessionId(java.util.UUID.fromString(id));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        // 验证所有权
        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(new SessionId(java.util.UUID.fromString(id)));
        }

        // 加载消息
        List<ChatMessage> messages = messageRepository.findBySessionId(new SessionId(java.util.UUID.fromString(id)));

        return toDetailResult(session, messages);
    }

    @Override
    public SessionPageResult pageByUserId(String userId, int page, int size, String status) {
        // authorizationPort.ensureResourceGranted(userId, "api.agentic.sessions.page");

        SessionStatus sessionStatus = status != null ? SessionStatus.of(status) : null;
        com.drizzlepal.domains.common.domain.structure.Pageable pageable = new com.drizzlepal.domains.common.domain.structure.Pageable(page - 1, size);

        // 简化实现：先查所有，再内存分页
        List<com.drizzlepal.domains.agentic.domain.model.aggregate.Session> sessions = sessionRepository.findByUserId(userId);

        // 状态过滤
        if (status != null && status.trim().isEmpty() == false) {
            sessions = sessions.stream()
                    .filter(s -> status.equalsIgnoreCase(s.getStatus().name()))
                    .collect(Collectors.toList());
        }

        long total = sessions.size();
        int start = (page - 1) * size;
        int end = Math.min(start + size, sessions.size());
        List<com.drizzlepal.domains.agentic.domain.model.aggregate.Session> pageSessions = sessions.subList(start, end);

        List<SessionResult> records = pageSessions.stream()
                .map(this::toResult)
                .collect(Collectors.toList());

        return new SessionPageResult(records, total, page, size);
    }

    @Override
    public SessionResult update(UpdateSessionCommand command, String userId) {
        // authorizationPort.ensureResourceGranted(userId, "api.agentic.sessions.update");

        SessionId sessionId = new SessionId(java.util.UUID.fromString(command.getId()));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        // 验证所有权
        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        if (command.getTitle() != null) {
            session.updateTitle(command.getTitle());
        }
        if (command.getModel() != null) {
            session.updateModel(command.getModel());
        }

        // 保存更新
        sessionRepository.save(session);
        return toResult(session);
    }

    @Override
    public void archive(String id, String userId) {
        // authorizationPort.ensureResourceGranted(userId, "api.agentic.sessions.archive");

        SessionId sessionId = new SessionId(java.util.UUID.fromString(id));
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
        // authorizationPort.ensureResourceGranted(userId, "api.agentic.sessions.restore");

        SessionId sessionId = new SessionId(java.util.UUID.fromString(id));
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
        // authorizationPort.ensureResourceGranted(userId, "api.agentic.sessions.delete");

        SessionId sessionId = new SessionId(java.util.UUID.fromString(id));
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
        // authorizationPort.ensureResourceGranted(userId, "api.agentic.sessions.send-message");

        SessionId sessionId = new SessionId(java.util.UUID.fromString(command.getSessionId()));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        if (!session.isActive()) {
            throw new IllegalStateException("会话已归档或删除，无法发送消息");
        }

        // 添加用户消息
        ChatMessage userMessage = session.addUserMessage(command.getContent());
        messageRepository.save(userMessage);

        // 保存会话（更新消息计数）
        sessionRepository.save(session);

        // TODO: 这里应该调用 LLM 服务生成助手回复
        // 目前返回占位回复
        ChatMessage assistantMessage = session.addAssistantMessage(
                "(对话后端尚未接入)", null
        );
        messageRepository.save(assistantMessage);
        sessionRepository.save(session);

        return toMessageResult(assistantMessage);
    }

    @Override
    public MessagePageResult getMessages(String sessionIdStr, String userId, int page, int size) {
        // authorizationPort.ensureResourceGranted(userId, "api.agentic.sessions.messages");

        SessionId sessionId = new SessionId(java.util.UUID.fromString(sessionIdStr));
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (!session.isOwnedBy(userId)) {
            throw new SessionNotFoundException(sessionId);
        }

        // 查询消息（按创建时间倒序）
        List<ChatMessage> allMessages = messageRepository.findBySessionId(new SessionId(java.util.UUID.fromString(sessionIdStr)));

        // 分页（按创建时间倒序）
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