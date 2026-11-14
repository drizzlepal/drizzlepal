package com.drizzlepal.domains.medgo.registration.application.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderNotFoundExceptionDomainException;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrderDomainAggregate;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderIdDomainValueObj;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfoDomainValueObj;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPortDomainPort;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RegistrationAdminAppServiceImplDomainServiceTest {

    @Test
    void shouldPageOrders() {
        RegistrationOrderRepositoryDomainRepository repo = mock(RegistrationOrderRepositoryDomainRepository.class);
        ShiftBookingPortDomainPort shiftBooking = mock(ShiftBookingPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        RegistrationAdminAppServiceImpl service = new RegistrationAdminAppServiceImpl(repo, shiftBooking, logger);
        when(repo.page(null, RegistrationStatusDomainEnum.PAID, null, LocalDate.of(2026, 1, 1), 1, 10))
                .thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        TestIo.input("status", "PAID");
        TestIo.output("total", service.page(null, RegistrationStatusDomainEnum.PAID, null, LocalDate.of(2026, 1, 1), 1, 10).getTotal());
        assertEquals(0, service.page(null, RegistrationStatusDomainEnum.PAID, null, LocalDate.of(2026, 1, 1), 1, 10).getTotal());
    }

    @Test
    void shouldCompleteOrder() {
        RegistrationOrderRepositoryDomainRepository repo = mock(RegistrationOrderRepositoryDomainRepository.class);
        ShiftBookingPortDomainPort shiftBooking = mock(ShiftBookingPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        RegistrationAdminAppServiceImpl service = new RegistrationAdminAppServiceImpl(repo, shiftBooking, logger);
        RegistrationOrderDomainAggregate order = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("order-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1",
                "张医生", "主治医师", "shift-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), "备注");
        order.pay("ALIPAY");
        when(repo.findById(new RegistrationOrderIdDomainValueObj("order-1"))).thenReturn(Optional.of(order));
        when(repo.save(any())).thenReturn(order);
        TestIo.input("orderId", "order-1");
        RegistrationAppDto completed = service.complete("order-1");
        TestIo.output("status", completed.getStatus());
        assertEquals(RegistrationStatusDomainEnum.COMPLETED.name(), completed.getStatus());
    }

    @Test
    void shouldRefundByShift() {
        RegistrationOrderRepositoryDomainRepository repo = mock(RegistrationOrderRepositoryDomainRepository.class);
        ShiftBookingPortDomainPort shiftBooking = mock(ShiftBookingPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        RegistrationAdminAppServiceImpl service = new RegistrationAdminAppServiceImpl(repo, shiftBooking, logger);
        RegistrationOrderDomainAggregate order1 = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("order-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1",
                "张医生", "主治医师", "shift-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), "备注");
        order1.pay("ALIPAY");
        when(repo.findByShiftIdAndStatusIn("shift-1",
                List.of(RegistrationStatusDomainEnum.PENDING, RegistrationStatusDomainEnum.PAID)))
                .thenReturn(List.of(order1));
        when(repo.save(any())).thenReturn(order1);
        TestIo.input("shiftId", "shift-1");
        int refunded = service.refundByShift("shift-1");
        TestIo.output("refunded", refunded);
        assertEquals(1, refunded);
        verify(shiftBooking).release("shift-1");
    }

    @Test
    void shouldThrowWhenOrderNotFound() {
        RegistrationOrderRepositoryDomainRepository repo = mock(RegistrationOrderRepositoryDomainRepository.class);
        ShiftBookingPortDomainPort shiftBooking = mock(ShiftBookingPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        RegistrationAdminAppServiceImpl service = new RegistrationAdminAppServiceImpl(repo, shiftBooking, logger);
        when(repo.findById(new RegistrationOrderIdDomainValueObj("order-9"))).thenReturn(Optional.empty());
        TestIo.input("orderId", "order-9");
        TestIo.output("exception", RegistrationOrderNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(RegistrationOrderNotFoundExceptionDomainException.class, () -> service.complete("order-9"));
    }

}
