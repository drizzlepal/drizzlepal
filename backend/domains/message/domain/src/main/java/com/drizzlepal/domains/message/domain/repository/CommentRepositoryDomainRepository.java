package com.drizzlepal.domains.message.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;

/** 评论领域仓储端口。 */
public interface CommentRepositoryDomainRepository extends DomainRepository {

    CommentDomainAggregate save(CommentDomainAggregate comment);

    Optional<CommentDomainAggregate> findById(String id);

    List<CommentDomainAggregate> findByTarget(String targetType, String targetId, int offset, int limit);

    long countByTarget(String targetType, String targetId);

    /**
     * 分页查询顶层评论（parent_id 为 NULL）。
     *
     * @param targetType
     *        目标资源类型
     * @param targetId
     *        目标资源主键 ID
     * @param offset
     *        偏移量
     * @param limit
     *        限制条数
     * @return 顶层评论列表
     */
    List<CommentDomainAggregate> findTopLevelByTarget(String targetType, String targetId, int offset, int limit);

    /**
     * 统计顶层评论总数（parent_id 为 NULL）。
     *
     * @param targetType
     *        目标资源类型
     * @param targetId
     *        目标资源主键 ID
     * @return 顶层评论总数
     */
    long countTopLevelByTarget(String targetType, String targetId);

    List<CommentDomainAggregate> findChildrenByParentId(String parentId);

    void deleteById(String id);

}
