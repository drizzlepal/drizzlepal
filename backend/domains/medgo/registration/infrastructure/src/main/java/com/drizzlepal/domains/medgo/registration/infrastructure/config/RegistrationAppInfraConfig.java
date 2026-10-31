package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAdminAppService;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAdminAppServiceImpl;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAppService;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAppServiceImpl;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPortDomainPort;

/** 挂号应用装配配置。 */
@Configuration
public class RegistrationAppInfraConfig implements InfrastructureConfig {

    @Bean
    public RegistrationAppService registrationService(
            RegistrationOrderRepositoryDomainRepository registrationQueryService,
            ShiftBookingPortDomainPort shiftBookingPort, DomainLogger domainLogger) {
        return new RegistrationAppServiceImpl(registrationQueryService, shiftBookingPort, domainLogger);
    }

    @Bean
    public RegistrationAdminAppService registrationAdminService(
            RegistrationOrderRepositoryDomainRepository registrationOrderRepository,
            ShiftBookingPortDomainPort shiftBookingPort, DomainLogger domainLogger) {
        return new RegistrationAdminAppServiceImpl(registrationOrderRepository, shiftBookingPort, domainLogger);
    }

}