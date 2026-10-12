package com.drizzlepal.domains.agentic.infrastructure.persistence.assembler;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessage;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRole;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ChatMessageDO;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

/** 消息聚合与数据对象转换器。 */
public final class ChatMessageAssembler implements InfrastructureAssembler {

    private ChatMessageAssembler() {}

    /**
     * 将消息聚合转换为数据对象。
     */
    public static ChatMessageDO toDO(ChatMessage message) {
        ChatMessageDO messageDO = new ChatMessageDO();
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
    public static ChatMessage toDomain(ChatMessageDO messageDO) {
        ChatMessage message = new ChatMessage(
                new MessageId(java.util.UUID.fromString(messageDO.getId())),
                new SessionId(java.util.UUID.fromString(messageDO.getSessionId())),
                MessageRole.valueOf(messageDO.getRole()),
                messageDO.getContent(),
                messageDO.getTokens(),
                messageDO.getMetadata()
        );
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