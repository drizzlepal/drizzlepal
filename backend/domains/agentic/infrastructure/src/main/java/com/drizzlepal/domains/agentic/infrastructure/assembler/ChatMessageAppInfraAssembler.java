package com.drizzlepal.domains.agentic.infrastructure.assembler;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessageDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRoleDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ChatMessageInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

/** 消息聚合与数据对象转换器。 */
public final class ChatMessageAppInfraAssembler implements InfrastructureAssembler {

    private ChatMessageAppInfraAssembler() {}

    /**
     * 将消息聚合转换为数据对象。
     */
    public static ChatMessageInfraDataObj toDO(ChatMessageDomainAggregate message) {
        ChatMessageInfraDataObj messageDO = new ChatMessageInfraDataObj();
        messageDO.setId(message.getId().getValue().toString());
        messageDO.setSessionId(message.getSessionId().getValue().toString());
        messageDO.setRole(message.getRole().name());
        messageDO.setContent(message.getContent());
        messageDO.setTokens(message.getTokens());
        messageDO.setMetadata(message.getMetadata());
        messageDO.setCreatedBy(message.getCreatedBy());
        messageDO.setCreatedAt(message.getCreatedAt());
        messageDO.setUpdatedBy(message.getUpdatedBy());
        messageDO.setUpdatedAt(message.getUpdatedAt());
        messageDO.setDeletedBy(message.getDeletedBy());
        messageDO.setDeletedAt(message.getDeletedAt());
        messageDO.setDeleted(message.isDeleted());
        return messageDO;
    }

    /**
     * 将消息数据对象转换为聚合。
     */
    public static ChatMessageDomainAggregate toDomain(ChatMessageInfraDataObj messageDO) {
        ChatMessageDomainAggregate message = new ChatMessageDomainAggregate(
                new MessageIdDomainValueObj(java.util.UUID.fromString(messageDO.getId())),
                new SessionIdDomainValueObj(java.util.UUID.fromString(messageDO.getSessionId())),
                MessageRoleDomainValueObj.valueOf(messageDO.getRole()), messageDO.getContent(), messageDO.getTokens(),
                messageDO.getMetadata());
        message.setCreatedBy(messageDO.getCreatedBy());
        message.setCreatedAt(messageDO.getCreatedAt());
        message.setUpdatedBy(messageDO.getUpdatedBy());
        message.setUpdatedAt(messageDO.getUpdatedAt());
        message.setDeletedBy(messageDO.getDeletedBy());
        message.setDeletedAt(messageDO.getDeletedAt());
        message.setDeleted(Boolean.TRUE.equals(messageDO.getDeleted()));
        return message;
    }
}