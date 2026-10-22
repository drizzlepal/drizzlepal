package com.drizzlepal.domains.message.infrastructure.controller.message.dto;

import com.drizzlepal.domains.message.application.command.CommentCreateCmd;
import jakarta.validation.constraints.NotBlank;

/** 发表评论/回复请求 DTO。 */
public class CommentCreateRequest {

    @NotBlank(message = "目标资源类型不能为空")
    private String targetType;

    @NotBlank(message = "目标资源 ID 不能为空")
    private String targetId;

    private String parentId;

    @NotBlank(message = "评论内容不能为空")
    private String content;

    public CommentCreateRequest() {
    }

    public CommentCreateRequest(String targetType, String targetId, String parentId, String content) {
        this.targetType = targetType;
        this.targetId = targetId;
        this.parentId = parentId;
        this.content = content;
    }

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

    public CommentCreateCmd toCommand() {
        return new CommentCreateCmd(targetType, targetId, parentId, content);
    }

}
