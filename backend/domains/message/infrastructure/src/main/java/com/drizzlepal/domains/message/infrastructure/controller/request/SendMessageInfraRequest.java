package com.drizzlepal.domains.message.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.message.application.dto.SendMessageAppDto;

/** 发送站内信请求 DTO。 */
public class SendMessageInfraRequest implements InfrastructureRequest {

    /** 接收方用户 ID。 */
    private String receiverId;

    /** 消息内容。 */
    private String content;

    /** 消息类型。 */
    private String type;

    /** 关联业务主键 ID。 */
    private String relatedId;

    /** 构造发送站内信请求 DTO。 */
    public SendMessageInfraRequest() {}

    /**
     * 以全参构造发送站内信请求 DTO。
     *
     * @param receiverId 接收方用户 ID
     * @param content    消息内容
     * @param type       消息类型
     * @param relatedId  关联业务主键 ID
     */
    public SendMessageInfraRequest(String receiverId, String content, String type, String relatedId) {
        this.receiverId = receiverId;
        this.content = content;
        this.type = type;
        this.relatedId = relatedId;
    }

    /** 获取接收方用户 ID。 */
    public String getReceiverId() {
        return receiverId;
    }

    /** 设置接收方用户 ID。 */
    public void setReceiverId(String receiverId) {
        this.receiverId = receiverId;
    }

    /** 获取消息内容。 */
    public String getContent() {
        return content;
    }

    /** 设置消息内容。 */
    public void setContent(String content) {
        this.content = content;
    }

    /** 获取消息类型。 */
    public String getType() {
        return type;
    }

    /** 设置消息类型。 */
    public void setType(String type) {
        this.type = type;
    }

    /** 获取关联业务主键 ID。 */
    public String getRelatedId() {
        return relatedId;
    }

    /** 设置关联业务主键 ID。 */
    public void setRelatedId(String relatedId) {
        this.relatedId = relatedId;
    }

    /**
     * 转换为应用层命令，并在转换前校验必填字段。
     *
     * @return 发送站内信命令
     * @throws AccessDeniedException 当必填字段缺失时抛出
     */
    public SendMessageAppDto toCommand() {
        validate();
        return new SendMessageAppDto(receiverId, content, type, relatedId);
    }

    /**
     * 校验必填字段。
     *
     * @throws AccessDeniedException 当 receiverId 或 content 缺失时抛出
     */
    public void validate() {
        if (receiverId == null || receiverId.isBlank()) {
            throw new AccessDeniedException("接收方用户 ID 不能为空");
        }
        if (content == null || content.isBlank()) {
            throw new AccessDeniedException("消息内容不能为空");
        }
        if (content.length() > 1024) {
            throw new AccessDeniedException("消息内容不能超过 1024 个字符");
        }
    }

}
