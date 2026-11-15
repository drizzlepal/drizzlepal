package com.drizzlepal.domains.message.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.MessageInfraDataObj;

/** 消息 DO 与领域模型之间的装配器。 */
@Component
public final class MessageInfraAssembler implements InfrastructureAssembler {

    /**
     * 构造消息 DO 装配器。
     */
    public MessageInfraAssembler() {}

    /**
     * 将消息领域模型转换为数据对象。
     *
     * @param message
     *        消息领域模型
     * @return 消息数据对象
     */
    public static MessageInfraDataObj toDataObject(MessageDomainAggregate message) {
        MessageInfraDataObj dataObject = new MessageInfraDataObj();
        dataObject.setId(message.getId());
        dataObject.setReceiverId(message.getReceiverId());
        dataObject.setSenderId(message.getSenderId());
        dataObject.setContent(message.getContent());
        dataObject.setType(message.getType());
        dataObject.setReadStatus(message.getReadStatus());
        dataObject.setRelatedId(message.getRelatedId());
        return dataObject;
    }

    /**
     * 将消息数据对象转换为领域模型。
     *
     * @param dataObject
     *        消息数据对象
     * @return 消息领域模型
     */
    public static MessageDomainAggregate toDomain(MessageInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        MessageDomainAggregate message = new MessageDomainAggregate(dataObject.getId(), dataObject.getReceiverId(),
                dataObject.getSenderId(), dataObject.getContent(), dataObject.getType());
        message.setReadStatus(dataObject.getReadStatus());
        message.setRelatedId(dataObject.getRelatedId());
        message.setCreatedAt(dataObject.getCreatedAt());
        message.setUpdatedAt(dataObject.getUpdatedAt());
        message.setCreatedBy(dataObject.getCreatedBy());
        message.setUpdatedBy(dataObject.getUpdatedBy());
        message.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        message.setDeletedBy(dataObject.getDeletedBy());
        message.setDeletedAt(dataObject.getDeletedAt());
        return message;
    }

}
