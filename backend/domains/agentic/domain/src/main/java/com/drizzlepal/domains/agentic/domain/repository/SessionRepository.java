package com.drizzlepal.domains.agentic.domain.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.Session;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatus;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.structure.PageResult;

import java.util.List;
import java.util.Optional;

/** 会话仓储端口。 */
public interface SessionRepository extends DomainRepository<Session, SessionId> {

    Session save(Session session);

    Optional<Session> findById(SessionId sessionId);

    /**
     * 按用户ID查询会话列表（按创建时间倒序）。
     */
    List<Session> findByUserId(String userId);

    /**
     * 按用户ID查询活跃会话列表（按创建时间倒序，限制条数）。
     */
    List<Session> findActiveByUserId(String userId, int limit);

    /**
     * 按用户ID分页查询会话（按创建时间倒序）。
     */
    PageResult<Session> findPageByUserId(String userId, int page, int size, SessionStatus status);

    /**
     * 按提供商ID查询会话列表。
     */
    List<Session> findByProviderId(String providerId);

    /**
     * 统计用户活跃会话数。
     */
    long countActiveByUserId(String userId);

    /**
     * 按ID软删除。
     */
    void deleteById(SessionId sessionId);

    /**
     * 按ID物理删除（仅用于测试/清理）。
     */
    void hardDeleteById(SessionId sessionId);
}