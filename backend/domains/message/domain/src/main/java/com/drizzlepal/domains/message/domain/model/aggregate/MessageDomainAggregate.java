package com.drizzlepal.domains.message.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

/** 站内消息聚合根。 */
public class MessageDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 消息主键
     */
    private final String id;

    /**
     * 接收方用户 ID
     */
    private String receiverId;

    /**
     * 发送方用户 ID
     */
    private String senderId;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 消息类型
     */
    private String type;

    /**
     * 是否已读
     */
    private Boolean readStatus;

    /**
     * 关联业务主键 ID
     */
    private String relatedId;

    /**
     * 构造消息聚合根。
     *
     * @param id
     *        消息主键
     * @param receiverId
     *        接收方用户 ID
     * @param senderId
     *        发送方用户 ID
     * @param content
     *        消息内容
     * @param type
     *        消息类型
     */
    public MessageDomainAggregate(String id, String receiverId, String senderId, String content, String type) {
        this.id = id;
        this.receiverId = receiverId;
        this.senderId = senderId;
        this.content = content;
        this.type = type;
        this.readStatus = Boolean.FALSE;
    }

    /** 获取消息主键。 */
    public String getId() {
        return id;
    }

    /** 获取接收方用户 ID。 */
    public String getReceiverId() {
        return receiverId;
    }

    /** 设置接收方用户 ID。 */
    public void setReceiverId(String receiverId) {
        this.receiverId = receiverId;
    }

    /** 获取发送方用户 ID。 */
    public String getSenderId() {
        return senderId;
    }

    /** 设置发送方用户 ID。 */
    public void setSenderId(String senderId) {
        this.senderId = senderId;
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

    /** 是否已读。 */
    public Boolean getReadStatus() {
        return readStatus;
    }

    /** 设置是否已读。 */
    public void setReadStatus(Boolean readStatus) {
        this.readStatus = readStatus;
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
     * 标记消息已读。
     */
    public void markRead() {
        this.readStatus = Boolean.TRUE;
        markUpdated(getUpdatedBy());
    }

}
