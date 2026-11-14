package com.drizzlepal.domains.medgo.shift.infrastructure.port;

import java.lang.reflect.Field;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfoDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.api.StaffingRpcApi;
import com.drizzlepal.domains.medgo.staffing.api.result.StaffingDoctorInfoRpcApiResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StaffingQueryInfraPortTest {

    @Test
    void findDoctor_shouldReturnEmptyWhenResultIsNull() throws Exception {
        StaffingQueryInfraPort port = new StaffingQueryInfraPort();
        StaffingRpcApi staffingApiService = mock(StaffingRpcApi.class);
        setStaffingApi(port, staffingApiService);
        when(staffingApiService.findDoctor("doctor-1")).thenReturn(null);

        TestIo.input("doctorId", "doctor-1");
        Optional<StaffingDoctorInfoDomainValueObj> result = port.findDoctor("doctor-1");
        TestIo.output("present", result.isPresent());

        assertTrue(result.isEmpty());
    }

    @Test
    void findDoctor_shouldWrapResultWhenPresent() throws Exception {
        StaffingQueryInfraPort port = new StaffingQueryInfraPort();
        StaffingRpcApi staffingApiService = mock(StaffingRpcApi.class);
        setStaffingApi(port, staffingApiService);
        StaffingDoctorInfoRpcApiResult rpcResult = new StaffingDoctorInfoRpcApiResult("doctor-2", "dept-2", "内科",
                "李四", "副主任医师", "擅长心内科", true);
        when(staffingApiService.findDoctor("doctor-2")).thenReturn(rpcResult);

        TestIo.input("doctorId", "doctor-2");
        Optional<StaffingDoctorInfoDomainValueObj> result = port.findDoctor("doctor-2");
        TestIo.output("name", result.map(StaffingDoctorInfoDomainValueObj::getName).orElse(null));

        assertTrue(result.isPresent());
        assertEquals("doctor-2", result.get().getId());
        assertEquals("dept-2", result.get().getDeptId());
        assertEquals("内科", result.get().getDeptName());
        assertEquals("李四", result.get().getName());
        assertEquals("副主任医师", result.get().getTitle());
        assertEquals("擅长心内科", result.get().getIntro());
        assertTrue(result.get().isAccepting());
    }

    @Test
    void findDepartmentName_shouldReturnEmptyWhenResultIsNull() throws Exception {
        StaffingQueryInfraPort port = new StaffingQueryInfraPort();
        StaffingRpcApi staffingApiService = mock(StaffingRpcApi.class);
        setStaffingApi(port, staffingApiService);
        when(staffingApiService.findDepartmentName("dept-1")).thenReturn(null);

        TestIo.input("deptId", "dept-1");
        Optional<String> result = port.findDepartmentName("dept-1");
        TestIo.output("present", result.isPresent());

        assertTrue(result.isEmpty());
    }

    @Test
    void findDepartmentName_shouldWrapNameWhenPresent() throws Exception {
        StaffingQueryInfraPort port = new StaffingQueryInfraPort();
        StaffingRpcApi staffingApiService = mock(StaffingRpcApi.class);
        setStaffingApi(port, staffingApiService);
        when(staffingApiService.findDepartmentName("dept-2")).thenReturn("内科");

        TestIo.input("deptId", "dept-2");
        Optional<String> result = port.findDepartmentName("dept-2");
        TestIo.output("name", result.orElse(null));

        assertTrue(result.isPresent());
        assertEquals("内科", result.get());
    }

    private static void setStaffingApi(StaffingQueryInfraPort port, StaffingRpcApi api) throws Exception {
        Field field = StaffingQueryInfraPort.class.getDeclaredField("staffingApiService");
        field.setAccessible(true);
        field.set(port, api);
    }
}
