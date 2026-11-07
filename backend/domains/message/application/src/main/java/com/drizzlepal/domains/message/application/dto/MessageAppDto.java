package com.drizzlepal.domains.message.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 站内消息响应 DTO。 */
public class MessageAppDto implements ApplicationDto {

    /**
     * 消息主键 ID
     */
    private final String id;

    /**
     * 接收方用户 ID
     */
    private final String receiverId;

    /**
     * 发送方用户 ID
     */
    private final String senderId;

    /**
     * 消息内容
     */
    private final String content;

    /**
     * 消息类型
     */
    private final String type;

    /**
     * 是否已读
     */
    private final Boolean readStatus;

    /**
     * 关联业务主键 ID
     */
    private final String relatedId;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 构造消息响应 DTO。
     *
     * @param id
     *        消息主键 ID
     * @param receiverId
     *        接收方用户 ID
     * @param senderId
     *        发送方用户 ID
     * @param content
     *        消息内容
     * @param type
     *        消息类型
     * @param readStatus
     *        是否已读
     * @param relatedId
     *        关联业务主键 ID
     * @param createdAt
     *        创建时间
     */
    public MessageAppDto(String id, String receiverId, String senderId, String content, String type, Boolean readStatus,
            String relatedId, LocalDateTime createdAt) {
        this.id = id;
        this.receiverId = receiverId;
        this.senderId = senderId;
        this.content = content;
        this.type = type;
        this.readStatus = readStatus;
        this.relatedId = relatedId;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getContent() {
        return content;
    }

    public String getType() {
        return type;
    }

    public Boolean getReadStatus() {
        return readStatus;
    }

    public String getRelatedId() {
        return relatedId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
