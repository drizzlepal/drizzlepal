package com.drizzlepal.domains.medgo.shift.infrastructure.controller.request;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        ShiftUpdateInfraRequest request = new ShiftUpdateInfraRequest();
        String timeRange = "09:00-13:00";
        BigDecimal fee = new BigDecimal("50.00");
        Integer totalQuota = 25;

        TestIo.input("timeRange", timeRange);
        TestIo.input("fee", fee);
        TestIo.input("totalQuota", totalQuota);
        request.setTimeRange(timeRange);
        request.setFee(fee);
        request.setTotalQuota(totalQuota);

        TestIo.output("timeRange", request.getTimeRange());
        TestIo.output("fee", request.getFee());
        TestIo.output("totalQuota", request.getTotalQuota());

        assertEquals(timeRange, request.getTimeRange());
        assertEquals(fee, request.getFee());
        assertEquals(totalQuota, request.getTotalQuota());
    }

    @Test
    void getters_shouldReturnNullWhenNotSet() {
        ShiftUpdateInfraRequest request = new ShiftUpdateInfraRequest();

        TestIo.input("timeRange", "unset");
        TestIo.output("timeRange", request.getTimeRange());
        TestIo.output("fee", request.getFee());
        TestIo.output("totalQuota", request.getTotalQuota());

        assertNull(request.getTimeRange());
        assertNull(request.getFee());
        assertNull(request.getTotalQuota());
    }
}
