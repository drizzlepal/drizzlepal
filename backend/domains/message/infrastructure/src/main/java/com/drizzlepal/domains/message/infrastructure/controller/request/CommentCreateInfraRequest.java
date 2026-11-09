package com.drizzlepal.domains.message.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.message.application.dto.CommentCreateAppDto;

/** 发表评论/回复请求 DTO。 */
public class CommentCreateInfraRequest implements InfrastructureRequest {

    /** 目标资源类型。 */
    private String targetType;

    /** 目标资源主键 ID。 */
    private String targetId;

    /** 父评论 ID，可为空。 */
    private String parentId;

    /** 评论内容。 */
    private String content;

    /** 构造发表评论/回复请求 DTO。 */
    public CommentCreateInfraRequest() {}

    /**
     * 以全参构造发表评论请求。
     *
     * @param targetType
     *        目标资源类型
     * @param targetId
     *        目标资源主键 ID
     * @param parentId
     *        父评论 ID，可为空
     * @param content
     *        评论内容
     */
    public CommentCreateInfraRequest(String targetType, String targetId, String parentId, String content) {
        this.targetType = targetType;
        this.targetId = targetId;
        this.parentId = parentId;
        this.content = content;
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

    /** 获取父评论 ID，可为空。 */
    public String getParentId() {
        return parentId;
    }

    /** 设置父评论 ID，可为空。 */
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
     * 转换为应用层命令，并在转换前校验必填字段。
     *
     * @return 发表评论命令
     * @throws AccessDeniedException
     *         当必填字段缺失时抛出
     */
    public CommentCreateAppDto toCommand() {
        validate();
        return new CommentCreateAppDto(targetType, targetId, parentId, content);
    }

    /**
     * 校验必填字段。
     *
     * @throws AccessDeniedException
     *         当 targetType、targetId 或 content 缺失时抛出
     */
    public void validate() {
        if (targetType == null || targetType.isBlank()) {
            throw new AccessDeniedException("目标资源类型不能为空");
        }
        if (targetId == null || targetId.isBlank()) {
            throw new AccessDeniedException("目标资源 ID 不能为空");
        }
        if (content == null || content.isBlank()) {
            throw new AccessDeniedException("评论内容不能为空");
        }
    }

}
