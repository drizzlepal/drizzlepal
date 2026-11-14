package com.drizzlepal.domains.medgo.registration.infrastructure.controller.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

/**
 * {@link RegistrationInfraResult} 轻量测试：构造全字段并调用全部 getter（该类被 JaCoCo
 * {@code *InfraResult} 排除，此处仅补足用户要求的覆盖）。
 */
class RegistrationInfraResultTest {

    @Test
    void getters_shouldCoverAllFields() {
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0, 0);
        RegistrationInfraResult result = new RegistrationInfraResult("order-1", "SN-1", "session-1",
                "张三", "13800000000", "110101199001011234", GenderDomainEnum.MALE, "dept-1", "内科",
                "doctor-1", "李医生", "主治医师", "shift-1", LocalDate.of(2026, 3, 3),
                SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), "PENDING", "WECHAT", "备注",
                now, now, now);

        TestIo.input("id", "order-1");
        TestIo.output("result", "id=" + result.getId() + ", serialNo=" + result.getSerialNo()
                + ", patientName=" + result.getPatientName() + ", gender=" + result.getGender()
                + ", deptId=" + result.getDeptId() + ", doctorName=" + result.getDoctorName()
                + ", shiftId=" + result.getShiftId() + ", date=" + result.getDate() + ", period="
                + result.getPeriod() + ", fee=" + result.getFee() + ", status=" + result.getStatus()
                + ", payChannel=" + result.getPayChannel() + ", remark=" + result.getRemark()
                + ", createdAt=" + result.getCreatedAt() + ", paidAt=" + result.getPaidAt()
                + ", cancelledAt=" + result.getCancelledAt());

        org.junit.jupiter.api.Assertions.assertEquals("order-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("SN-1", result.getSerialNo());
        org.junit.jupiter.api.Assertions.assertEquals("session-1", result.getSessionId());
        org.junit.jupiter.api.Assertions.assertEquals("张三", result.getPatientName());
        org.junit.jupiter.api.Assertions.assertEquals("13800000000", result.getPatientPhone());
        org.junit.jupiter.api.Assertions.assertEquals("110101199001011234", result.getPatientIdCard());
        org.junit.jupiter.api.Assertions.assertEquals(GenderDomainEnum.MALE, result.getGender());
        org.junit.jupiter.api.Assertions.assertEquals("dept-1", result.getDeptId());
        org.junit.jupiter.api.Assertions.assertEquals("内科", result.getDeptName());
        org.junit.jupiter.api.Assertions.assertEquals("doctor-1", result.getDoctorId());
        org.junit.jupiter.api.Assertions.assertEquals("李医生", result.getDoctorName());
        org.junit.jupiter.api.Assertions.assertEquals("主治医师", result.getDoctorTitle());
        org.junit.jupiter.api.Assertions.assertEquals("shift-1", result.getShiftId());
        org.junit.jupiter.api.Assertions.assertEquals(LocalDate.of(2026, 3, 3), result.getDate());
        org.junit.jupiter.api.Assertions.assertEquals(SlotPeriodDomainEnum.MORNING, result.getPeriod());
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("50.00"), result.getFee());
        org.junit.jupiter.api.Assertions.assertEquals("PENDING", result.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("WECHAT", result.getPayChannel());
        org.junit.jupiter.api.Assertions.assertEquals("备注", result.getRemark());
        org.junit.jupiter.api.Assertions.assertEquals(now, result.getCreatedAt());
        org.junit.jupiter.api.Assertions.assertEquals(now, result.getPaidAt());
        org.junit.jupiter.api.Assertions.assertEquals(now, result.getCancelledAt());
    }
}
