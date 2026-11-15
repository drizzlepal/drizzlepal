package com.drizzlepal.domains.message.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 发送站内信命令。 */
public class SendMessageAppDto implements ApplicationDto {

    /**
     * 接收方用户 ID
     */
    private final String receiverId;

    /**
     * 消息内容
     */
    private final String content;

    /**
     * 消息类型
     */
    private final String type;

    /**
     * 关联业务主键 ID
     */
    private final String relatedId;

    /**
     * 构造发送站内信命令。
     *
     * @param receiverId 接收方用户 ID
     * @param content    消息内容
     * @param type       消息类型
     * @param relatedId  关联业务主键 ID
     */
    public SendMessageAppDto(String receiverId, String content, String type, String relatedId) {
        this.receiverId = receiverId;
        this.content = content;
        this.type = type;
        this.relatedId = relatedId;
    }

    /** 获取接收方用户 ID。 */
    public String getReceiverId() {
        return receiverId;
    }

    /** 获取消息内容。 */
    public String getContent() {
        return content;
    }

    /** 获取消息类型。 */
    public String getType() {
        return type;
    }

    /** 获取关联业务主键 ID。 */
    public String getRelatedId() {
        return relatedId;
    }

}
