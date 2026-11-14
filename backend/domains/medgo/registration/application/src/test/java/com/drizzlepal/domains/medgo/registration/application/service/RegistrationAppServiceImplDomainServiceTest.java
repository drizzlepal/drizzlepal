package com.drizzlepal.domains.medgo.registration.application.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.dto.CreateRegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.application.exception.RegistrationSessionRequiredAppException;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderNotFoundExceptionDomainException;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderOwnershipExceptionDomainException;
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

class RegistrationAppServiceImplDomainServiceTest {

    @Test
    void shouldCreateOrderAndLockSlot() {
        RegistrationOrderRepositoryDomainRepository repo = mock(RegistrationOrderRepositoryDomainRepository.class);
        ShiftBookingPortDomainPort shiftBooking = mock(ShiftBookingPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        RegistrationAppServiceImpl service = new RegistrationAppServiceImpl(repo, shiftBooking, logger);
        ShiftBookingInfoDomainValueObj info = new ShiftBookingInfoDomainValueObj(
                "shift-1", "doctor-1", "张三", "主治医师", "dept-1", "心内科",
                LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING, "08:00-12:00",
                new BigDecimal("50.00"), 20, 5, "可用");
        when(shiftBooking.findByShiftId("shift-1")).thenReturn(info);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CreateRegistrationAppDto cmd = new CreateRegistrationAppDto(
                "session-1", "shift-1", "张三", "13800000000", "110101199001011234",
                GenderDomainEnum.MALE, "备注");
        TestIo.input("sessionId", "session-1");
        TestIo.output("shiftId", service.create(cmd).getShiftId());
        assertEquals("shift-1", service.create(cmd).getShiftId());
        verify(shiftBooking, times(2)).tryOccupy("shift-1");
    }

    @Test
    void shouldThrowWhenSessionIdBlank() {
        RegistrationOrderRepositoryDomainRepository repo = mock(RegistrationOrderRepositoryDomainRepository.class);
        ShiftBookingPortDomainPort shiftBooking = mock(ShiftBookingPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        RegistrationAppServiceImpl service = new RegistrationAppServiceImpl(repo, shiftBooking, logger);
        CreateRegistrationAppDto cmd = new CreateRegistrationAppDto(
                "   ", "shift-1", "张三", "13800000000", "110101199001011234",
                GenderDomainEnum.MALE, "备注");
        TestIo.input("sessionId", "   ");
        TestIo.output("exception", RegistrationSessionRequiredAppException.class.getSimpleName());
        assertThrows(RegistrationSessionRequiredAppException.class, () -> service.create(cmd));
    }

    @Test
    void shouldPayAndCancelAndFind() {
        RegistrationOrderRepositoryDomainRepository repo = mock(RegistrationOrderRepositoryDomainRepository.class);
        ShiftBookingPortDomainPort shiftBooking = mock(ShiftBookingPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        RegistrationAppServiceImpl service = new RegistrationAppServiceImpl(repo, shiftBooking, logger);
        RegistrationOrderDomainAggregate order = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("order-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1",
                "张医生", "主治医师", "shift-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), "备注");
        when(repo.findById(new RegistrationOrderIdDomainValueObj("order-1"))).thenReturn(Optional.of(order));
        when(repo.save(any())).thenReturn(order);
        TestIo.input("orderId", "order-1");
        TestIo.output("sessionId", order.getSessionId());
        TestIo.output("channel", "ALIPAY");
        RegistrationAppDto paid = service.pay("order-1", "session-1", "ALIPAY");
        assertEquals("ALIPAY", paid.getPayChannel());
        assertEquals(RegistrationStatusDomainEnum.PAID.name(), paid.getStatus());
        RegistrationAppDto cancelled = service.cancel("order-1", "session-1");
        assertEquals(RegistrationStatusDomainEnum.CANCELLED.name(), cancelled.getStatus());
        RegistrationAppDto found = service.findById("order-1", "session-1");
        assertEquals("order-1", found.getId());
        verify(shiftBooking).release("shift-1");
    }

    @Test
    void shouldThrowWhenOrderNotFoundOrNotOwned() {
        RegistrationOrderRepositoryDomainRepository repo = mock(RegistrationOrderRepositoryDomainRepository.class);
        ShiftBookingPortDomainPort shiftBooking = mock(ShiftBookingPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        RegistrationAppServiceImpl service = new RegistrationAppServiceImpl(repo, shiftBooking, logger);
        when(repo.findById(new RegistrationOrderIdDomainValueObj("order-9"))).thenReturn(Optional.empty());
        TestIo.input("orderId", "order-9");
        TestIo.output("exception", RegistrationOrderNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(RegistrationOrderNotFoundExceptionDomainException.class, () -> service.pay("order-9", "session-1", "ALIPAY"));
        assertThrows(RegistrationOrderNotFoundExceptionDomainException.class, () -> service.cancel("order-9", "session-1"));
        assertThrows(RegistrationOrderNotFoundExceptionDomainException.class, () -> service.findById("order-9", "session-1"));
        RegistrationOrderDomainAggregate order = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("order-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1",
                "张医生", "主治医师", "shift-1", LocalDate.of(2026, 1, 15),
                SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), "备注");
        when(repo.findById(new RegistrationOrderIdDomainValueObj("order-1"))).thenReturn(Optional.of(order));
        TestIo.input("sessionId", "session-2");
        TestIo.output("exception", RegistrationOrderOwnershipExceptionDomainException.class.getSimpleName());
        assertThrows(RegistrationOrderOwnershipExceptionDomainException.class, () -> service.pay("order-1", "session-2", "ALIPAY"));
        assertThrows(RegistrationOrderOwnershipExceptionDomainException.class, () -> service.cancel("order-1", "session-2"));
        assertThrows(RegistrationOrderOwnershipExceptionDomainException.class, () -> service.findById("order-1", "session-2"));
    }

    @Test
    void shouldListBySession() {
        RegistrationOrderRepositoryDomainRepository repo = mock(RegistrationOrderRepositoryDomainRepository.class);
        ShiftBookingPortDomainPort shiftBooking = mock(ShiftBookingPortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        RegistrationAppServiceImpl service = new RegistrationAppServiceImpl(repo, shiftBooking, logger);
        when(repo.listBySession(anyString(), anySet(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        TestIo.input("sessionId", "session-1");
        TestIo.output("total", service.listBySession("session-1", Set.of(), LocalDate.of(2026, 1, 1), 1, 10).getTotal());
        assertEquals(0, service.listBySession("session-1", Set.of(), LocalDate.of(2026, 1, 1), 1, 10).getTotal());
        TestIo.input("sessionId", "   ");
        TestIo.output("exception", RegistrationSessionRequiredAppException.class.getSimpleName());
        assertThrows(RegistrationSessionRequiredAppException.class,
                () -> service.listBySession("   ", Set.of(), LocalDate.of(2026, 1, 1), 1, 10));
    }

}
