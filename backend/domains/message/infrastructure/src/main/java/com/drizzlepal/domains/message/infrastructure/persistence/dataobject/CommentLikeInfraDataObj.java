package com.drizzlepal.domains.message.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 评论点赞记录数据对象，映射 message.comment_likes 表。 */
@TableName("message.comment_likes")
public class CommentLikeInfraDataObj extends BaseAuditDO {

    /** 评论 ID。 */
    private String commentId;

    /** 点赞用户 ID。 */
    private String userId;

    /** 获取评论 ID。 */
    public String getCommentId() {
        return commentId;
    }

    /** 设置评论 ID。 */
    public void setCommentId(String commentId) {
        this.commentId = commentId;
    }

    /** 获取点赞用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 设置点赞用户 ID。 */
    public void setUserId(String userId) {
        this.userId = userId;
    }

}
