package com.drizzlepal.domains.schedule.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.schedule.application.ScheduleService;
import com.drizzlepal.domains.schedule.application.ScheduleServiceImpl;
import com.drizzlepal.domains.schedule.application.admin.ScheduleAdminService;
import com.drizzlepal.domains.schedule.application.admin.ScheduleAdminServiceImpl;
import com.drizzlepal.domains.schedule.application.authorization.ScheduleAuthorizationPort;
import com.drizzlepal.domains.schedule.application.query.ScheduleQuery;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPort;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepository;

@Configuration
public class ScheduleApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public ScheduleService scheduleService(ScheduleRepository scheduleRepository, DomainLogger domainLogger,
            TagQueryPort tagQueryPort) {
        return new ScheduleServiceImpl(scheduleRepository, domainLogger, tagQueryPort);
    }

    @Bean
    public ScheduleAdminService scheduleAdminService(ScheduleRepository scheduleRepository, ScheduleQuery scheduleQuery,
            DomainLogger domainLogger, TagQueryPort tagQueryPort, ScheduleAuthorizationPort scheduleAuthorizationPort) {
        return new ScheduleAdminServiceImpl(scheduleRepository, scheduleQuery, domainLogger, tagQueryPort,
                scheduleAuthorizationPort);
    }

}
