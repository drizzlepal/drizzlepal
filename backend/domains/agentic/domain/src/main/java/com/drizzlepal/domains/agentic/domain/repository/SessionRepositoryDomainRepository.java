package com.drizzlepal.domains.agentic.domain.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatusDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

/** 会话仓储端口。 */
public interface SessionRepositoryDomainRepository extends DomainRepository {

    /** 保存会话。 */
    SessionDomainAggregate save(SessionDomainAggregate session);

    /** 按 ID 查找会话。 */
    Optional<SessionDomainAggregate> findById(SessionIdDomainValueObj sessionId);

    /**
     * 按用户ID查询会话列表（按创建时间倒序）。
     */
    List<SessionDomainAggregate> findByUserId(String userId);

    /**
     * 按用户ID查询活跃会话列表（按创建时间倒序，限制条数）。
     */
    List<SessionDomainAggregate> findActiveByUserId(String userId, int limit);

    /**
     * 按用户ID分页查询会话（按创建时间倒序）。
     */
    PageResult<SessionDomainAggregate> findPageByUserId(String userId, int page, int size,
            SessionStatusDomainAggregate status);

    /**
     * 按提供商ID查询会话列表。
     */
    List<SessionDomainAggregate> findByProviderId(String providerId);

    /**
     * 统计用户活跃会话数。
     */
    long countActiveByUserId(String userId);

    /**
     * 按ID软删除。
     */
    void deleteById(SessionIdDomainValueObj sessionId);

    /**
     * 按ID物理删除（仅用于测试/清理）。
     */
    void hardDeleteById(SessionIdDomainValueObj sessionId);
}