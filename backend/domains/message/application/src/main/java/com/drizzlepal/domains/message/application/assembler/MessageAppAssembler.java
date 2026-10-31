package com.drizzlepal.domains.message.application.assembler;

import com.drizzlepal.domains.message.application.dto.MessageAppDto;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.common.application.assembler.ApplicationAssembler;

/** 消息领域模型与 DTO 之间的装配器。 */
public final class MessageAppAssembler implements ApplicationAssembler {

    private MessageAppAssembler() {}

    /**
     * 将消息领域模型转换为 DTO。
     *
     * @param message
     *        消息领域模型
     * @return 消息 DTO
     */
    public static MessageAppDto toDto(MessageDomainAggregate message) {
        return new MessageAppDto(message.getId(), message.getReceiverId(), message.getSenderId(), message.getContent(),
                message.getType(), message.getReadStatus(), message.getRelatedId(), message.getCreatedAt());
    }

}
