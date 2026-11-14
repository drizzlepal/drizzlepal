package com.drizzlepal.domains.medgo.registration.domain.model.aggregate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderStateExceptionDomainException;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderIdDomainValueObj;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationOrderTestAggregate implements DomainAggregate {

    @Test
    void shouldConstructWithPendingStatus() {
        RegistrationOrderDomainAggregate order = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("order-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1", "张医生", "主治医师",
                "shift-1", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"),
                "备注");
        TestIo.input("id", "order-1");
        TestIo.output("status", order.getStatus().name());
        assertEquals("SN-1", order.getSerialNo());
        assertEquals("session-1", order.getSessionId());
        assertEquals("张三", order.getPatientName());
        assertEquals("13800000000", order.getPatientPhone());
        assertEquals("110101199001011234", order.getPatientIdCard());
        assertEquals(GenderDomainEnum.MALE, order.getGender());
        assertEquals("dept-1", order.getDeptId());
        assertEquals("心内科", order.getDeptName());
        assertEquals("doctor-1", order.getDoctorId());
        assertEquals("张医生", order.getDoctorName());
        assertEquals("主治医师", order.getDoctorTitle());
        assertEquals("shift-1", order.getShiftId());
        assertEquals(LocalDate.of(2026, 1, 15), order.getShiftDate());
        assertEquals(SlotPeriodDomainEnum.MORNING, order.getPeriod());
        assertEquals(new BigDecimal("50.00"), order.getFee());
        assertEquals("备注", order.getRemark());
        assertEquals(RegistrationStatusDomainEnum.PENDING, order.getStatus());
    }

    @Test
    void shouldRejectBlankSessionIdAndPatientName() {
        TestIo.input("sessionId", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new RegistrationOrderDomainAggregate(new RegistrationOrderIdDomainValueObj("order-1"), "SN-1",
                        "   ", "张三", "13800000000", "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科",
                        "doctor-1", "张医生", "主治医师", "shift-1", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING,
                        new BigDecimal("50.00"), null));
        assertThrows(IllegalArgumentException.class,
                () -> new RegistrationOrderDomainAggregate(new RegistrationOrderIdDomainValueObj("order-1"), "SN-1",
                        "session-1", "   ", "13800000000", "110101199001011234", GenderDomainEnum.MALE, "dept-1",
                        "心内科", "doctor-1", "张医生", "主治医师", "shift-1", LocalDate.of(2026, 1, 15),
                        SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), null));
    }

    @Test
    void shouldPayAndCancel() {
        RegistrationOrderDomainAggregate order = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("order-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1", "张医生", "主治医师",
                "shift-1", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), null);
        order.pay("ALIPAY");
        TestIo.output("status", order.getStatus().name());
        TestIo.output("payChannel", order.getPayChannel());
        assertEquals(RegistrationStatusDomainEnum.PAID, order.getStatus());
        assertEquals("ALIPAY", order.getPayChannel());
        assertNotNull(order.getPaidAt());
        order.cancel();
        assertEquals(RegistrationStatusDomainEnum.CANCELLED, order.getStatus());
        assertNotNull(order.getCancelledAt());
    }

    @Test
    void shouldThrowWhenPayNotPendingOrCancelNotPendingOrPaid() {
        RegistrationOrderDomainAggregate paid = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("order-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1", "张医生", "主治医师",
                "shift-1", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), null);
        paid.pay("ALIPAY");
        TestIo.input("status", "PAID");
        TestIo.output("exception", RegistrationOrderStateExceptionDomainException.class.getSimpleName());
        assertThrows(RegistrationOrderStateExceptionDomainException.class, () -> paid.pay("ALIPAY"));
        // 已支付状态：取消/退号/完成合法；再次支付非法
        paid.cancel();
        assertEquals(RegistrationStatusDomainEnum.CANCELLED, paid.getStatus());
        assertThrows(RegistrationOrderStateExceptionDomainException.class, () -> paid.pay("ALIPAY"));
        assertThrows(RegistrationOrderStateExceptionDomainException.class, paid::closeAsRefund);
        assertThrows(RegistrationOrderStateExceptionDomainException.class, paid::complete);

        RegistrationOrderDomainAggregate cancelled = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("order-2"), "SN-2", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1", "张医生", "主治医师",
                "shift-1", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), null);
        cancelled.cancel();
        assertThrows(RegistrationOrderStateExceptionDomainException.class, () -> cancelled.pay("ALIPAY"));
        assertThrows(RegistrationOrderStateExceptionDomainException.class, cancelled::closeAsRefund);
        assertThrows(RegistrationOrderStateExceptionDomainException.class, cancelled::complete);
    }

    private void restoreSetsPendingWhenStatusNull(RegistrationOrderDomainAggregate order) {
        order.restore(null, "WECHAT", LocalDateTime.of(2026, 1, 15, 10, 0), null);
        TestIo.output("status", order.getStatus().name());
        TestIo.output("payChannel", order.getPayChannel());
        assertEquals(RegistrationStatusDomainEnum.PENDING, order.getStatus());
        assertEquals("WECHAT", order.getPayChannel());
        assertEquals(LocalDateTime.of(2026, 1, 15, 10, 0), order.getPaidAt());
    }

    @Test
    void shouldCompleteWhenPaidAndRestore() {
        RegistrationOrderDomainAggregate order = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("order-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1", "张医生", "主治医师",
                "shift-1", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), null);
        order.pay("ALIPAY");
        order.complete();
        TestIo.output("status", order.getStatus().name());
        assertEquals(RegistrationStatusDomainEnum.COMPLETED, order.getStatus());
        order.restore(null, "WECHAT", LocalDateTime.of(2026, 1, 15, 10, 0), null);
        TestIo.output("status", order.getStatus().name());
        TestIo.output("payChannel", order.getPayChannel());
        assertEquals(RegistrationStatusDomainEnum.PENDING, order.getStatus());
        assertEquals("WECHAT", order.getPayChannel());
        assertEquals(LocalDateTime.of(2026, 1, 15, 10, 0), order.getPaidAt());
    }

}
