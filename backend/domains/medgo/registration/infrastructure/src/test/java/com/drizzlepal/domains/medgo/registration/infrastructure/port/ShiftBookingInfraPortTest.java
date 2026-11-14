package com.drizzlepal.domains.medgo.registration.infrastructure.port;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.apache.dubbo.rpc.RpcException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.registration.application.exception.RegistrationShiftUnavailableAppException;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfoDomainValueObj;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shift.api.ShiftRpcApi;
import com.drizzlepal.domains.medgo.shift.api.result.ShiftBookingInfoRpcApiResult;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/**
 * {@link ShiftBookingInfraPort} 单测：Mockito mock {@link ShiftRpcApi}，经反射注入，覆盖占号/释放/
 * 查询的正常调用与 {@link RpcException} 及降级空值分支。
 */
class ShiftBookingInfraPortTest {

    private final ShiftRpcApi shiftApi = mock(ShiftRpcApi.class);
    private final ShiftBookingInfraPort port = new ShiftBookingInfraPort();

    public ShiftBookingInfraPortTest() {
        ReflectionTestUtils.setField(port, "shiftApiService", shiftApi);
    }

    private ShiftBookingInfoRpcApiResult result() {
        return new ShiftBookingInfoRpcApiResult("s1", "doctor-1", "李医生", "主治医师", "dept-1", "内科",
                LocalDate.of(2026, 3, 3), "MORNING", "08:00-12:00", new BigDecimal("50.00"), 10, 3,
                "AVAILABLE");
    }

    @Test
    void findByShiftId_shouldReturnValueObject() {
        TestIo.input("shiftId", "s1");
        when(shiftApi.findByShiftId("s1")).thenReturn(result());

        ShiftBookingInfoDomainValueObj vo = port.findByShiftId("s1");

        org.junit.jupiter.api.Assertions.assertEquals("s1", vo.getShiftId());
        org.junit.jupiter.api.Assertions.assertEquals("李医生", vo.getDoctorName());
        org.junit.jupiter.api.Assertions.assertEquals(SlotPeriodDomainEnum.MORNING, vo.getPeriod());
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("50.00"), vo.getFee());

        TestIo.output("vo", "shiftId=" + vo.getShiftId() + ", doctor=" + vo.getDoctorName()
                + ", period=" + vo.getPeriod() + ", fee=" + vo.getFee());
    }

    @Test
    void findByShiftId_shouldThrowWhenRpcException() {
        TestIo.input("shiftId", "s1");
        when(shiftApi.findByShiftId("s1")).thenThrow(new RpcException("rpc down"));

        org.junit.jupiter.api.Assertions.assertThrows(RegistrationShiftUnavailableAppException.class,
                () -> port.findByShiftId("s1"));

        TestIo.output("exception", "RegistrationShiftUnavailableAppException");
    }

    @Test
    void findByShiftId_shouldThrowWhenResultIsNull() {
        TestIo.input("shiftId", "s1");
        when(shiftApi.findByShiftId("s1")).thenReturn(null);

        org.junit.jupiter.api.Assertions.assertThrows(RegistrationShiftUnavailableAppException.class,
                () -> port.findByShiftId("s1"));

        TestIo.output("exception", "RegistrationShiftUnavailableAppException");
    }

    @Test
    void tryOccupy_shouldInvokeRpc() {
        TestIo.input("shiftId", "s1");

        port.tryOccupy("s1");

        verify(shiftApi, times(1)).tryOccupy("s1");
        TestIo.output("result", "tryOccupyCalled=true");
    }

    @Test
    void tryOccupy_shouldThrowWhenRpcException() {
        TestIo.input("shiftId", "s1");
        doThrow(new RpcException("rpc down")).when(shiftApi).tryOccupy("s1");

        org.junit.jupiter.api.Assertions.assertThrows(RegistrationShiftUnavailableAppException.class,
                () -> port.tryOccupy("s1"));

        TestIo.output("exception", "RegistrationShiftUnavailableAppException");
    }

    @Test
    void release_shouldInvokeRpc() {
        TestIo.input("shiftId", "s1");

        port.release("s1");

        verify(shiftApi, times(1)).release("s1");
        TestIo.output("result", "releaseCalled=true");
    }

    @Test
    void release_shouldThrowWhenRpcException() {
        TestIo.input("shiftId", "s1");
        doThrow(new RpcException("rpc down")).when(shiftApi).release("s1");

        org.junit.jupiter.api.Assertions.assertThrows(RegistrationShiftUnavailableAppException.class,
                () -> port.release("s1"));

        TestIo.output("exception", "RegistrationShiftUnavailableAppException");
    }

}
