package com.drizzlepal.domains.message.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 站内消息数据对象，映射 message.messages 表。 */
@TableName("message.messages")
public class MessageInfraDataObj extends BaseAuditDO {

    /** 接收方用户 ID。 */
    private String receiverId; // 接收方用户 ID

    /** 发送方用户 ID。 */
    private String senderId; // 发送方用户 ID

    /** 消息内容。 */
    private String content; // 消息内容

    /** 消息类型。 */
    private String type; // 消息类型

    /** 是否已读。 */
    private Boolean readStatus; // 是否已读

    /** 关联业务主键 ID。 */
    private String relatedId; // 关联业务主键 ID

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

    /** 获取是否已读。 */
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

}
