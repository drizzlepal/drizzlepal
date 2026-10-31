package com.drizzlepal.domains.message.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 发表评论/回复命令。 */
public class CommentCreateAppDto implements ApplicationDto {

    private final String targetType;

    private final String targetId;

    private final String parentId;

    private final String content;

    /**
     * 构造发表评论/回复命令。
     *
     * @param targetType
     *        目标资源类型
     * @param targetId
     *        目标资源主键 ID
     * @param parentId
     *        父评论 ID，顶层评论为 null
     * @param content
     *        评论内容
     */
    public CommentCreateAppDto(String targetType, String targetId, String parentId, String content) {
        this.targetType = targetType;
        this.targetId = targetId;
        this.parentId = parentId;
        this.content = content;
    }

    public String getTargetType() {
        return targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public String getParentId() {
        return parentId;
    }

    public String getContent() {
        return content;
    }

}
