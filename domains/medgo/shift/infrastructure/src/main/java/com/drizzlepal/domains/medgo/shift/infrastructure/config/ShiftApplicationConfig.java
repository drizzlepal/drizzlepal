package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.medgo.shift.application.ShiftQueryService;
import com.drizzlepal.domains.medgo.shift.application.admin.ShiftAdminService;
import com.drizzlepal.domains.medgo.shift.application.admin.ShiftAdminServiceImpl;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepository;
import com.drizzlepal.domains.medgo.staffing.domain.port.StaffingQueryPort;

/** 号源排班应用装配配置。 */
@Configuration
public class ShiftApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public ShiftAdminService shiftAdminService(DoctorShiftRepository doctorShiftRepository,
            ShiftQueryService shiftQueryService, StaffingQueryPort staffingQueryPort, DomainLogger domainLogger) {
        return new ShiftAdminServiceImpl(doctorShiftRepository, shiftQueryService, staffingQueryPort, domainLogger);
    }

}