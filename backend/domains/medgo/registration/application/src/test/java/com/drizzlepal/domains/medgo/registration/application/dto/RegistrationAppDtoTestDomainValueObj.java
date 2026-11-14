package com.drizzlepal.domains.medgo.registration.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        RegistrationAppDto dto = new RegistrationAppDto(
                "order-1", "SN-1", "session-1", "张三", "13800000000", "110101199001011234",
                GenderDomainEnum.MALE, "dept-1", "心内科", "doctor-1", "张医生", "主治医师",
                "shift-1", LocalDate.of(2026, 1, 15), SlotPeriodDomainEnum.MORNING,
                new BigDecimal("50.00"), "PAID", "ALIPAY", "备注",
                LocalDateTime.of(2026, 1, 15, 10, 0), LocalDateTime.of(2026, 1, 15, 10, 5),
                LocalDateTime.of(2026, 1, 16, 10, 0));
        TestIo.input("id", "order-1");
        TestIo.output("status", dto.getStatus());
        assertEquals("order-1", dto.getId());
        assertEquals("SN-1", dto.getSerialNo());
        assertEquals("session-1", dto.getSessionId());
        assertEquals("张三", dto.getPatientName());
        assertEquals("13800000000", dto.getPatientPhone());
        assertEquals("110101199001011234", dto.getPatientIdCard());
        assertEquals(GenderDomainEnum.MALE, dto.getGender());
        assertEquals("dept-1", dto.getDeptId());
        assertEquals("心内科", dto.getDeptName());
        assertEquals("doctor-1", dto.getDoctorId());
        assertEquals("张医生", dto.getDoctorName());
        assertEquals("主治医师", dto.getDoctorTitle());
        assertEquals("shift-1", dto.getShiftId());
        assertEquals(LocalDate.of(2026, 1, 15), dto.getDate());
        assertEquals(SlotPeriodDomainEnum.MORNING, dto.getPeriod());
        assertEquals(new BigDecimal("50.00"), dto.getFee());
        assertEquals("PAID", dto.getStatus());
        assertEquals("ALIPAY", dto.getPayChannel());
        assertEquals("备注", dto.getRemark());
        assertEquals(LocalDateTime.of(2026, 1, 15, 10, 0), dto.getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 1, 15, 10, 5), dto.getPaidAt());
        assertEquals(LocalDateTime.of(2026, 1, 16, 10, 0), dto.getCancelledAt());
    }

}
