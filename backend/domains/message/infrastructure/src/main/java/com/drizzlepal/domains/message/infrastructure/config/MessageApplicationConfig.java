package com.drizzlepal.domains.message.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.message.application.service.MessageService;
import com.drizzlepal.domains.message.application.service.impl.MessageServiceImpl;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/** 消息与评论应用层装配配置。 */
@Configuration
public class MessageApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public MessageService messageService(
            com.drizzlepal.domains.message.domain.port.MessageRepository messageRepository,
            com.drizzlepal.domains.message.domain.port.CommentRepository commentRepository,
            com.drizzlepal.domains.message.application.assembler.MessageAssembler messageAssembler,
            com.drizzlepal.domains.message.application.assembler.CommentAssembler commentAssembler) {
        return new MessageServiceImpl(messageRepository, commentRepository, messageAssembler, commentAssembler);
    }

}
