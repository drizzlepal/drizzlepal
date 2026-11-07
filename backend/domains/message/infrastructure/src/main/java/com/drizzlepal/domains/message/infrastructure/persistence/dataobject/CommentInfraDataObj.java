package com.drizzlepal.domains.message.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 评论数据对象，映射 message.comments 表。 */
@TableName("message.comments")
public class CommentInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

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

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

    public String getAuthorId() {
        return authorId;
    }

    public void setAuthorId(String authorId) {
        this.authorId = authorId;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

}
