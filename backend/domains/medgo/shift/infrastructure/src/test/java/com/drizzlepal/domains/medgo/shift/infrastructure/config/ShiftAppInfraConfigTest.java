package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.medgo.shift.application.service.ShiftAdminAppService;
import com.drizzlepal.domains.medgo.shift.application.service.ShiftAdminAppServiceImpl;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPortDomainPort;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShiftAppInfraConfigTest {

    @Test
    void shiftAdminService_shouldCreateAppService() {
        ShiftAppInfraConfig config = new ShiftAppInfraConfig();
        DoctorShiftRepositoryDomainRepository repository = mock(DoctorShiftRepositoryDomainRepository.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DomainLogger domainLogger = mock(DomainLogger.class);

        TestIo.input("bean", "shiftAdminService");
        ShiftAdminAppService service = config.shiftAdminService(repository, staffingQueryPort, domainLogger);
        TestIo.output("instance", service.getClass().getName());

        assertNotNull(service);
        assertTrue(service instanceof ShiftAdminAppServiceImpl);
        assertEquals("com.drizzlepal.domains.medgo.shift.application.service.ShiftAdminAppServiceImpl",
                service.getClass().getName());
    }
}
