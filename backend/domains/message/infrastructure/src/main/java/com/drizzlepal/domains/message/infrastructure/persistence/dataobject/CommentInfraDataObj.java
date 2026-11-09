package com.drizzlepal.domains.message.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 评论数据对象，映射 message.comments 表。 */
@TableName("message.comments")
public class CommentInfraDataObj extends BaseAuditDO {

    /** 目标资源类型。 */
    private String targetType; // 目标资源类型

    /** 目标资源主键 ID。 */
    private String targetId; // 目标资源主键 ID

    /** 评论作者用户 ID。 */
    private String authorId; // 评论作者用户 ID

    /** 父评论 ID，顶层评论为 null。 */
    private String parentId; // 父评论 ID，顶层评论为 null

    /** 评论内容。 */
    private String content; // 评论内容

    /** 点赞数。 */
    private Integer likeCount; // 点赞数

    /** 评论状态。 */
    private String status; // 评论状态

    /** 获取目标资源类型。 */
    public String getTargetType() {
        return targetType;
    }

    /** 设置目标资源类型。 */
    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    /** 获取目标资源主键 ID。 */
    public String getTargetId() {
        return targetId;
    }

    /** 设置目标资源主键 ID。 */
    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

    /** 获取评论作者用户 ID。 */
    public String getAuthorId() {
        return authorId;
    }

    /** 设置评论作者用户 ID。 */
    public void setAuthorId(String authorId) {
        this.authorId = authorId;
    }

    /** 获取父评论 ID，顶层评论为 null。 */
    public String getParentId() {
        return parentId;
    }

    /** 设置父评论 ID，顶层评论为 null。 */
    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    /** 获取评论内容。 */
    public String getContent() {
        return content;
    }

    /** 设置评论内容。 */
    public void setContent(String content) {
        this.content = content;
    }

    /** 获取点赞数。 */
    public Integer getLikeCount() {
        return likeCount;
    }

    /** 设置点赞数。 */
    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    /** 获取评论状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置评论状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

}
