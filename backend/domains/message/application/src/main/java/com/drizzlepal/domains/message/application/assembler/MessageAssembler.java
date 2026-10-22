package com.drizzlepal.domains.message.application.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.message.application.result.MessageDTO;
import com.drizzlepal.domains.message.domain.Message;

/** 消息领域模型与 DTO 之间的装配器。 */
@Component
public class MessageAssembler {

    /**
     * 将消息领域模型转换为 DTO。
     *
     * @param message
     *        消息领域模型
     * @return 消息 DTO
     */
    public MessageDTO toDto(Message message) {
        return new MessageDTO(message.getId(), message.getReceiverId(), message.getSenderId(), message.getContent(),
                message.getType(), message.getReadStatus(), message.getRelatedId(), message.getCreatedAt());
    }

}
