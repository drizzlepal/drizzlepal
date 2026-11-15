package com.drizzlepal.domains.message.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.message.application.service.NotificationPrefAppService;
import com.drizzlepal.domains.message.application.service.NotificationPrefAppServiceImpl;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.message.infrastructure.persistence.repository.NotificationPrefInfraRepository;

/** 用户通知偏好应用层装配配置。 */
@Configuration
public class NotificationPrefInfraConfig implements InfrastructureConfig {

    @Bean
    public NotificationPrefAppService notificationPrefService(
            NotificationPrefInfraRepository prefRepository) {
        return new NotificationPrefAppServiceImpl(prefRepository);
    }

}
