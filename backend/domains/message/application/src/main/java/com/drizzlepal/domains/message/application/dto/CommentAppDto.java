package com.drizzlepal.domains.message.application.dto;

import java.time.LocalDateTime;
import java.util.List;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 评论响应 DTO。 */
public class CommentAppDto implements ApplicationDto {

    /**
     * 评论主键 ID
     */
    private final String id;

    /**
     * 目标资源类型
     */
    private final String targetType;

    /**
     * 目标资源主键 ID
     */
    private final String targetId;

    /**
     * 评论作者用户 ID
     */
    private final String authorId;

    /**
     * 评论作者昵称/展示名
     */
    private final String authorName;

    /**
     * 父评论 ID，顶层评论为 null
     */
    private final String parentId;

    /**
     * 评论内容
     */
    private final String content;

    /**
     * 点赞数
     */
    private final Integer likeCount;

    /**
     * 评论状态
     */
    private final String status;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 嵌套子评论
     */
    private final List<CommentAppDto> children;

    /**
     * 构造评论响应 DTO。
     *
     * @param id
     *        评论主键 ID
     * @param targetType
     *        目标资源类型
     * @param targetId
     *        目标资源主键 ID
     * @param authorId
     *        评论作者用户 ID
     * @param authorName
     *        评论作者昵称/展示名
     * @param parentId
     *        父评论 ID，顶层评论为 null
     * @param content
     *        评论内容
     * @param likeCount
     *        点赞数
     * @param status
     *        评论状态
     * @param createdAt
     *        创建时间
     * @param children
     *        嵌套子评论
     */
    public CommentAppDto(String id, String targetType, String targetId, String authorId, String authorName,
            String parentId, String content, Integer likeCount, String status, LocalDateTime createdAt,
            List<CommentAppDto> children) {
        this.id = id;
        this.targetType = targetType;
        this.targetId = targetId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.parentId = parentId;
        this.content = content;
        this.likeCount = likeCount;
        this.status = status;
        this.createdAt = createdAt;
        this.children = children == null ? List.of() : List.copyOf(children);
    }

    /** 获取评论主键 ID。 */
    public String getId() {
        return id;
    }

    /** 获取目标资源类型。 */
    public String getTargetType() {
        return targetType;
    }

    /** 获取目标资源主键 ID。 */
    public String getTargetId() {
        return targetId;
    }

    /** 获取评论作者用户 ID。 */
    public String getAuthorId() {
        return authorId;
    }

    /** 获取评论作者昵称/展示名。 */
    public String getAuthorName() {
        return authorName;
    }

    /** 获取父评论 ID，顶层评论为 null。 */
    public String getParentId() {
        return parentId;
    }

    /** 获取评论内容。 */
    public String getContent() {
        return content;
    }

    /** 获取点赞数。 */
    public Integer getLikeCount() {
        return likeCount;
    }

    /** 获取评论状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取嵌套子评论。 */
    public List<CommentAppDto> getChildren() {
        return children;
    }

}
