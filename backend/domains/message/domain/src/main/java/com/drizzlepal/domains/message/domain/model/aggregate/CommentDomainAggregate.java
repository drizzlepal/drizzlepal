package com.drizzlepal.domains.message.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

/** 评论聚合根，支持嵌套回复（最多两层：顶层评论 + 一级回复）。 */
public class CommentDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 评论主键
     */
    private final String id;

    /**
     * 目标资源类型
     */
    private String targetType;

    /**
     * 目标资源主键 ID
     */
    private String targetId;

    /**
     * 评论作者用户 ID
     */
    private String authorId;

    /**
     * 父评论 ID，顶层评论为 null
     */
    private String parentId;

    /**
     * 评论内容
     */
    private String content;

    /**
     * 点赞数
     */
    private Integer likeCount;

    /**
     * 评论状态
     */
    private String status;

    /**
     * 构造评论聚合根。
     *
     * @param id
     *        评论主键
     * @param targetType
     *        目标资源类型
     * @param targetId
     *        目标资源主键 ID
     * @param authorId
     *        评论作者用户 ID
     * @param parentId
     *        父评论 ID，顶层评论为 null
     * @param content
     *        评论内容
     */
    public CommentDomainAggregate(String id, String targetType, String targetId, String authorId, String parentId,
            String content) {
        this.id = id;
        this.targetType = targetType;
        this.targetId = targetId;
        this.authorId = authorId;
        this.parentId = parentId;
        this.content = content;
        this.likeCount = Integer.valueOf(0);
        this.status = "NORMAL";
    }

    /** 获取评论主键。 */
    public String getId() {
        return id;
    }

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

    /** 获取父评论 ID。 */
    public String getParentId() {
        return parentId;
    }

    /** 设置父评论 ID。 */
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

    /**
     * 更新评论内容（内容不能为空）。
     *
     * @param newContent
     *        新评论内容
     */
    public void updateContent(String newContent) {
        if (newContent == null || newContent.isBlank()) {
            throw new IllegalArgumentException("评论内容不能为空");
        }
        this.content = newContent;
    }

    /** 获取点赞数。 */
    public Integer getLikeCount() {
        return likeCount;
    }

    /**
     * 点赞（赞数 +1）。
     */
    public void like() {
        this.likeCount = (this.likeCount == null ? 0 : this.likeCount) + 1;
    }

    /**
     * 取消点赞（赞数 -1，最低为 0）。
     */
    public void unlike() {
        if (this.likeCount != null && this.likeCount > 0) {
            this.likeCount = this.likeCount - 1;
        }
    }

    /**
     * 恢复点赞数（持久化回填用）。
     *
     * @param likeCount
     *        点赞数
     */
    public void restoreLikeCount(Integer likeCount) {
        this.likeCount = likeCount == null ? 0 : likeCount;
    }

    /** 获取评论状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置评论状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * 发布评论（状态置为 PUBLISHED）。
     */
    public void publish() {
        this.status = "PUBLISHED";
    }

    /**
     * 隐藏评论（状态置为 HIDDEN）。
     */
    public void hide() {
        this.status = "HIDDEN";
    }

    /**
     * 恢复评论（状态置为 NORMAL）。
     */
    public void restore() {
        this.status = "NORMAL";
    }

    /**
     * 判断是否为顶层评论。
     *
     * @return 父评论 ID 为 null 返回 {@code true}
     */
    public boolean isTopLevel() {
        return parentId == null;
    }

    /**
     * 判断指定的父评论是否已是一级回复（即已有 parentId），若是则不允许再作为回复目标。
     *
     * @param parent
     *        父评论聚合根
     * @return 若父评论本身已有 parentId（已是一级回复）返回 {@code true}
     */
    public boolean isParentAlreadyNested(CommentDomainAggregate parent) {
        return parent != null && !parent.isTopLevel();
    }

}
