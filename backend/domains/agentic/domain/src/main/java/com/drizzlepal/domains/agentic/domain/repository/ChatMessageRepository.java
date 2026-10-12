package com.drizzlepal.domains.agentic.domain.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessage;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.structure.PageResult;

import java.util.List;
import java.util.Optional;

/** 消息仓储端口。 */
public interface ChatMessageRepository extends DomainRepository<ChatMessage, MessageId> {

    ChatMessage save(ChatMessage message);

    Optional<ChatMessage> findById(MessageId messageId);

    /**
     * 按会话ID查询消息列表（按创建时间正序）。
     */
    List<ChatMessage> findBySessionId(SessionId sessionId);

    /**
     * 获取会话最近 N 条消息（按创建时间倒序，取前 limit 条，再反转为正序）。
     */
    List<ChatMessage> findRecentBySessionId(SessionId sessionId, int limit);

    /**
     * 按会话ID分页查询消息（按创建时间倒序）。
     */
    PageResult<ChatMessage> findPageBySessionId(SessionId sessionId, int page, int size);

    /**
     * 统计会话消息总数。
     */
    long countBySessionId(SessionId sessionId);

    /**
     * 按会话ID删除所有消息（级联删除）。
     */
    void deleteBySessionId(SessionId sessionId);
}