package com.drizzlepal.domains.message.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.message.domain.model.aggregate.Comment;

/** 评论领域仓储端口。 */
public interface CommentRepository extends DomainRepository {

    Comment save(Comment comment);

    Optional<Comment> findById(String id);

    List<Comment> findByTarget(String targetType, String targetId, int offset, int limit);

    long countByTarget(String targetType, String targetId);

    /**
     * 分页查询顶层评论（parent_id 为 NULL）。
     *
     * @param targetType 目标资源类型
     * @param targetId   目标资源主键 ID
     * @param offset     偏移量
     * @param limit      限制条数
     * @return 顶层评论列表
     */
    List<Comment> findTopLevelByTarget(String targetType, String targetId, int offset, int limit);

    /**
     * 统计顶层评论总数（parent_id 为 NULL）。
     *
     * @param targetType 目标资源类型
     * @param targetId   目标资源主键 ID
     * @return 顶层评论总数
     */
    long countTopLevelByTarget(String targetType, String targetId);

    List<Comment> findChildrenByParentId(String parentId);

    void deleteById(String id);

}
