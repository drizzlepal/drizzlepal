package com.drizzlepal.domains.message.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.message.application.service.MessageAppService;
import com.drizzlepal.domains.message.application.service.MessageAppServiceImpl;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** 消息与评论应用层装配配置。 */
@Configuration
public class MessageAppInfraConfig implements InfrastructureConfig {

    @Bean
    public MessageAppService messageService(
            com.drizzlepal.domains.message.domain.repository.MessageRepositoryDomainRepository messageRepository,
            com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository commentRepository,
            com.drizzlepal.domains.message.domain.repository.CommentLikeDomainRepository commentLikeRepository) {
        return new MessageAppServiceImpl(messageRepository, commentRepository, commentLikeRepository);
    }

}
