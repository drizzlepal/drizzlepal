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

    public String getId() {
        return id;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(String receiverId) {
        this.receiverId = receiverId;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Boolean getReadStatus() {
        return readStatus;
    }

    public void setReadStatus(Boolean readStatus) {
        this.readStatus = readStatus;
    }

    public String getRelatedId() {
        return relatedId;
    }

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
