package com.drizzlepal.domains.agentic.domain.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessageDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

/** 消息仓储端口。 */
public interface ChatMessageRepositoryDomainRepository extends DomainRepository {

    /** 保存消息。 */
    ChatMessageDomainAggregate save(ChatMessageDomainAggregate message);

    /** 按 ID 查找消息。 */
    Optional<ChatMessageDomainAggregate> findById(MessageIdDomainValueObj messageId);

    /**
     * 按会话ID查询消息列表（按创建时间正序）。
     */
    List<ChatMessageDomainAggregate> findBySessionId(SessionIdDomainValueObj sessionId);

    /**
     * 获取会话最近 N 条消息（按创建时间倒序，取前 limit 条，再反转为正序）。
     */
    List<ChatMessageDomainAggregate> findRecentBySessionId(SessionIdDomainValueObj sessionId, int limit);

    /**
     * 按会话ID分页查询消息（按创建时间倒序）。
     */
    PageResult<ChatMessageDomainAggregate> findPageBySessionId(SessionIdDomainValueObj sessionId, int page, int size);

    /**
     * 统计会话消息总数。
     */
    long countBySessionId(SessionIdDomainValueObj sessionId);

    /**
     * 按会话ID删除所有消息（级联删除）。
     */
    void deleteBySessionId(SessionIdDomainValueObj sessionId);
}