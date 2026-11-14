package com.drizzlepal.domains.medgo.shift.infrastructure.dubbo.mock;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.staffing.api.result.StaffingDoctorInfoRpcApiResult;

import static org.junit.jupiter.api.Assertions.*;

class StaffingRpcApiMockTest {

    @Test
    void findDoctor_shouldReturnNullAndLogWarn() {
        StaffingRpcApiMock mock = new StaffingRpcApiMock();

        TestIo.input("doctorId", "doctor-1");
        StaffingDoctorInfoRpcApiResult result = mock.findDoctor("doctor-1");
        TestIo.output("result", result == null ? "null" : result.getId());

        assertNull(result);
    }

    @Test
    void findDepartmentName_shouldReturnNullAndLogWarn() {
        StaffingRpcApiMock mock = new StaffingRpcApiMock();

        TestIo.input("deptId", "dept-1");
        String result = mock.findDepartmentName("dept-1");
        TestIo.output("result", result == null ? "null" : result);

        assertNull(result);
    }
}
