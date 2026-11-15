package com.drizzlepal.domains.message.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;

/** 评论点赞记录领域仓储端口。 */
public interface CommentLikeDomainRepository extends DomainRepository {

    /** 查询用户是否已点赞指定评论。 */
    boolean existsByCommentIdAndUserId(String commentId, String userId);

    /** 保存点赞记录。 */
    void save(String commentId, String userId);

    /** 软删除用户对指定评论的点赞记录。 */
    void deleteByCommentIdAndUserId(String commentId, String userId);

    /** 统计指定评论的点赞总数。 */
    long countByCommentId(String commentId);

}
