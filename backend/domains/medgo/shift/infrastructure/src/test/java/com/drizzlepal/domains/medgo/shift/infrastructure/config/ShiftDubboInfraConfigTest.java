package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.staffing.api.StaffingRpcApi;

import static org.junit.jupiter.api.Assertions.*;

class ShiftDubboInfraConfigTest {

    @Test
    void staffingApiService_shouldBuildReferenceBeanWithMock() {
        ShiftDubboInfraConfig config = new ShiftDubboInfraConfig();

        TestIo.input("interface", "StaffingRpcApi");
        ReferenceBean<StaffingRpcApi> bean = config.staffingApiService();
        TestIo.output("notNull", Boolean.toString(bean != null));

        assertNotNull(bean);
    }
}
