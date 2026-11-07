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

    public String getId() {
        return id;
    }

    public String getTargetType() {
        return targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public String getAuthorId() {
        return authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getParentId() {
        return parentId;
    }

    public String getContent() {
        return content;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<CommentAppDto> getChildren() {
        return children;
    }

}
