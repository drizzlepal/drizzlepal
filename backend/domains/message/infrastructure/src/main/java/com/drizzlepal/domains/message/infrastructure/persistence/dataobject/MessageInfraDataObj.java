package com.drizzlepal.domains.message.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 站内消息数据对象，映射 message.messages 表。 */
@TableName("message.messages")
public class MessageInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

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

}
