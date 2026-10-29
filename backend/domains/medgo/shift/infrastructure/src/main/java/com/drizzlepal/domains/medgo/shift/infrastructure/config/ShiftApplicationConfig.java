package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.medgo.shift.application.service.ShiftAdminAppService;
import com.drizzlepal.domains.medgo.shift.application.service.ShiftAdminAppServiceImpl;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepository;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPort;

/** 号源排班应用装配配置。 */
@Configuration
public class ShiftApplicationConfig implements InfrastructureConfig {

    @Bean
    public ShiftAdminAppService shiftAdminService(DoctorShiftRepository doctorShiftRepository,
            StaffingQueryPort staffingQueryPort, DomainLogger domainLogger) {
        return new ShiftAdminAppServiceImpl(doctorShiftRepository, staffingQueryPort, domainLogger);
    }

}