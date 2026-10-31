package com.drizzlepal.domains.schedule.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.schedule.application.port.ScheduleAuthorizationAppPort;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppServiceImpl;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppServiceImpl;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;

@Configuration
public class ScheduleAppInfraConfig implements InfrastructureConfig {

    @Bean
    public ScheduleAppService scheduleService(ScheduleRepositoryDomainRepository scheduleRepository,
            DomainLogger domainLogger, TagQueryPortDomainPort tagQueryPort) {
        return new ScheduleAppServiceImpl(scheduleRepository, domainLogger, tagQueryPort);
    }

    @Bean
    public ScheduleAdminAppService scheduleAdminService(ScheduleRepositoryDomainRepository scheduleRepository,
            DomainLogger domainLogger, TagQueryPortDomainPort tagQueryPort,
            ScheduleAuthorizationAppPort scheduleAuthorizationPort) {
        return new ScheduleAdminAppServiceImpl(scheduleRepository, domainLogger, tagQueryPort,
                scheduleAuthorizationPort);
    }

}
