package com.drizzlepal.domains.medgo.staffing.infrastructure.api;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundDomainException;
import com.drizzlepal.domains.medgo.staffing.api.result.StaffingDoctorInfoRpcApiResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingQueryAppService;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StaffingQueryInfraApiTest {

    @Test
    void shouldFindDoctor() {
        StaffingQueryAppService service = mock(StaffingQueryAppService.class);
        DoctorAppDto dto = new DoctorAppDto("doctor-1", "dept-1", "心内科", "张三",
                DoctorTitleDomainEnum.CHIEF, "主任医师", List.of("心内科"), "intro",
                "avatar.jpg", java.math.BigDecimal.ZERO, 0, true, null);
        when(service.getDoctor("doctor-1")).thenReturn(dto);
        StaffingQueryInfraApi api = new StaffingQueryInfraApi(service);
        TestIo.input("doctorId", "doctor-1");
        StaffingDoctorInfoRpcApiResult result = api.findDoctor("doctor-1");
        TestIo.output("name", result.getName());
        assertNotNull(result);
        assertEquals("doctor-1", result.getId());
        assertEquals("张三", result.getName());
    }

    @Test
    void shouldReturnNullWhenDoctorNotFound() {
        StaffingQueryAppService service = mock(StaffingQueryAppService.class);
        when(service.getDoctor("unknown")).thenThrow(new DoctorNotFoundDomainException("unknown"));
        StaffingQueryInfraApi api = new StaffingQueryInfraApi(service);
        TestIo.input("doctorId", "unknown");
        StaffingDoctorInfoRpcApiResult result = api.findDoctor("unknown");
        TestIo.output("result", result);
        assertNull(result);
    }

    @Test
    void shouldFindDepartmentName() {
        StaffingQueryAppService service = mock(StaffingQueryAppService.class);
        when(service.getDepartmentName("dept-1")).thenReturn(Optional.of("心内科"));
        when(service.getDepartmentName("unknown")).thenReturn(Optional.empty());
        StaffingQueryInfraApi api = new StaffingQueryInfraApi(service);
        TestIo.input("deptId", "dept-1");
        String name = api.findDepartmentName("dept-1");
        TestIo.output("departmentName", name);
        assertEquals("心内科", name);
        assertNull(api.findDepartmentName("unknown"));
    }

}
