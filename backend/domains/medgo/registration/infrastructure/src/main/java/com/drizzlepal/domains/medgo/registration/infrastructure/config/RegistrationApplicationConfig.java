package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAdminService;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAdminServiceImpl;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationService;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationServiceImpl;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepository;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPort;

/** 挂号应用装配配置。 */
@Configuration
public class RegistrationApplicationConfig implements InfrastructureConfig {

    @Bean
    public RegistrationService registrationService(RegistrationOrderRepository registrationQueryService,
            ShiftBookingPort shiftBookingPort, DomainLogger domainLogger) {
        return new RegistrationServiceImpl(registrationQueryService, shiftBookingPort, domainLogger);
    }

    @Bean
    public RegistrationAdminService registrationAdminService(RegistrationOrderRepository registrationOrderRepository,
            ShiftBookingPort shiftBookingPort, DomainLogger domainLogger) {
        return new RegistrationAdminServiceImpl(registrationOrderRepository, shiftBookingPort, domainLogger);
    }

}