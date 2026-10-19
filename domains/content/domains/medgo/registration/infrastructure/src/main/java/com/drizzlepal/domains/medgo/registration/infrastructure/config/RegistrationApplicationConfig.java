package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.medgo.registration.application.RegistrationQueryService;
import com.drizzlepal.domains.medgo.registration.application.RegistrationService;
import com.drizzlepal.domains.medgo.registration.application.RegistrationServiceImpl;
import com.drizzlepal.domains.medgo.registration.application.admin.RegistrationAdminService;
import com.drizzlepal.domains.medgo.registration.application.admin.RegistrationAdminServiceImpl;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepository;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPort;

/** 挂号应用装配配置。 */
@Configuration
public class RegistrationApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public RegistrationService registrationService(RegistrationOrderRepository registrationOrderRepository,
            RegistrationQueryService registrationQueryService, ShiftBookingPort shiftBookingPort,
            DomainLogger domainLogger) {
        return new RegistrationServiceImpl(registrationOrderRepository, registrationQueryService, shiftBookingPort,
                domainLogger);
    }

    @Bean
    public RegistrationAdminService registrationAdminService(RegistrationOrderRepository registrationOrderRepository,
            RegistrationQueryService registrationQueryService, ShiftBookingPort shiftBookingPort,
            DomainLogger domainLogger) {
        return new RegistrationAdminServiceImpl(registrationOrderRepository, registrationQueryService,
                shiftBookingPort, domainLogger);
    }

}