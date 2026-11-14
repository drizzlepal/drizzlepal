package com.drizzlepal.domains.medgo.registration.infrastructure.assembler;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrderDomainAggregate;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderIdDomainValueObj;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.registration.infrastructure.persistence.dataobject.RegistrationOrderInfraDataObj;

/**
 * {@link RegistrationOrderInfraAssembler} 单测：覆盖 {@code toDomain}、{@code toDataObject} 及
 * {@code parseGender}/{@code parsePeriod}/{@code parseStatus} 的空值/空白/合法/非法分支。
 */
class RegistrationOrderInfraAssemblerTest {

    private final RegistrationOrderInfraAssembler assembler = new RegistrationOrderInfraAssembler();

    private RegistrationOrderInfraDataObj newDataObject(String gender, String period, String status) {
        RegistrationOrderInfraDataObj dataObject = new RegistrationOrderInfraDataObj();
        dataObject.setId("id-1");
        dataObject.setSerialNo("SN-1");
        dataObject.setSessionId("session-1");
        dataObject.setPatientName("张三");
        dataObject.setPatientPhone("13800000000");
        dataObject.setPatientIdCard("110101199001011234");
        dataObject.setGender(gender);
        dataObject.setDeptId("dept-1");
        dataObject.setDeptName("内科");
        dataObject.setDoctorId("doctor-1");
        dataObject.setDoctorName("李医生");
        dataObject.setDoctorTitle("主治医师");
        dataObject.setShiftId("shift-1");
        dataObject.setShiftDate(LocalDate.of(2026, 3, 3));
        dataObject.setPeriod(period);
        dataObject.setFee(new BigDecimal("50.00"));
        dataObject.setStatus(status);
        dataObject.setPayChannel("WECHAT");
        dataObject.setRemark("备注");
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0, 0);
        dataObject.setPaidAt(now);
        dataObject.setCancelledAt(now);
        dataObject.setDeleted(Boolean.FALSE);
        dataObject.setCreatedAt(now);
        dataObject.setUpdatedAt(now);
        dataObject.setDeletedAt(now);
        dataObject.setCreatedBy("user-1");
        dataObject.setUpdatedBy("user-1");
        dataObject.setDeletedBy("user-1");
        return dataObject;
    }

    @Test
    void toDomain_shouldReturnNullWhenDataObjectIsNull() {
        TestIo.input("dataObject", "null");

        org.junit.jupiter.api.Assertions.assertNull(assembler.toDomain(null));

        TestIo.output("result", "null");
    }

    @Test
    void toDomain_shouldMapAllFieldsWhenValidEnums() {
        TestIo.input("gender", "MALE");
        TestIo.input("period", "AFTERNOON");
        TestIo.input("status", "COMPLETED");

        RegistrationOrderDomainAggregate order = assembler.toDomain(newDataObject("MALE", "AFTERNOON", "COMPLETED"));

        org.junit.jupiter.api.Assertions.assertEquals("id-1", order.getId().getValue());
        org.junit.jupiter.api.Assertions.assertEquals("SN-1", order.getSerialNo());
        org.junit.jupiter.api.Assertions.assertEquals("session-1", order.getSessionId());
        org.junit.jupiter.api.Assertions.assertEquals("张三", order.getPatientName());
        org.junit.jupiter.api.Assertions.assertEquals(GenderDomainEnum.MALE, order.getGender());
        org.junit.jupiter.api.Assertions
                .assertEquals("dept-1", order.getDeptId());
        org.junit.jupiter.api.Assertions.assertEquals("内科", order.getDeptName());
        org.junit.jupiter.api.Assertions.assertEquals("doctor-1", order.getDoctorId());
        org.junit.jupiter.api.Assertions.assertEquals("李医生", order.getDoctorName());
        org.junit.jupiter.api.Assertions.assertEquals("主治医师", order.getDoctorTitle());
        org.junit.jupiter.api.Assertions.assertEquals("shift-1", order.getShiftId());
        org.junit.jupiter.api.Assertions.assertEquals(LocalDate.of(2026, 3, 3), order.getShiftDate());
        org.junit.jupiter.api.Assertions.assertEquals(SlotPeriodDomainEnum.AFTERNOON, order.getPeriod());
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("50.00"), order.getFee());
        org.junit.jupiter.api.Assertions.assertEquals(RegistrationStatusDomainEnum.COMPLETED, order.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("WECHAT", order.getPayChannel());
        org.junit.jupiter.api.Assertions.assertEquals("备注", order.getRemark());

        TestIo.output("result", "id=" + order.getId().getValue() + ", gender=" + order.getGender() + ", period="
                + order.getPeriod() + ", status=" + order.getStatus());
    }

    @Test
    void toDomain_shouldMapUnknownDefaultWhenEnumsBlank() {
        TestIo.input("gender", "blank");
        TestIo.input("period", "blank");
        TestIo.input("status", "blank");

        RegistrationOrderDomainAggregate order = assembler.toDomain(newDataObject("", "", ""));

        org.junit.jupiter.api.Assertions.assertEquals(GenderDomainEnum.UNKNOWN, order.getGender());
        org.junit.jupiter.api.Assertions.assertEquals(SlotPeriodDomainEnum.MORNING, order.getPeriod());
        org.junit.jupiter.api.Assertions.assertEquals(RegistrationStatusDomainEnum.PENDING, order.getStatus());

        TestIo.output("result", "gender=UNKNOWN,period=MORNING,status=PENDING");
    }

    @Test
    void toDomain_shouldMapUnknownDefaultWhenEnumsInvalid() {
        TestIo.input("gender", "invalid");
        TestIo.input("period", "invalid");
        TestIo.input("status", "invalid");

        RegistrationOrderDomainAggregate order = assembler.toDomain(newDataObject("XXX", "ZZZ", "ZZZ"));

        org.junit.jupiter.api.Assertions.assertEquals(GenderDomainEnum.UNKNOWN, order.getGender());
        org.junit.jupiter.api.Assertions.assertEquals(SlotPeriodDomainEnum.MORNING, order.getPeriod());
        org.junit.jupiter.api.Assertions.assertEquals(RegistrationStatusDomainEnum.PENDING, order.getStatus());

        TestIo.output("result", "gender=UNKNOWN,period=MORNING,status=PENDING");
    }

    @Test
    void toDomain_shouldCoverNullEnumAndAuditFields() {
        TestIo.input("gender", "null");
        TestIo.input("period", "null");
        TestIo.input("status", "null");

        RegistrationOrderInfraDataObj dataObject = newDataObject(null, null, null);
        dataObject.setCreatedBy(null);
        dataObject.setUpdatedBy(null);
        dataObject.setDeletedBy(null);

        RegistrationOrderDomainAggregate order = assembler.toDomain(dataObject);

        org.junit.jupiter.api.Assertions.assertEquals(GenderDomainEnum.UNKNOWN, order.getGender());
        org.junit.jupiter.api.Assertions.assertEquals(SlotPeriodDomainEnum.MORNING, order.getPeriod());
        org.junit.jupiter.api.Assertions.assertEquals(RegistrationStatusDomainEnum.PENDING, order.getStatus());
        org.junit.jupiter.api.Assertions.assertFalse(order.isDeleted());

        TestIo.output("result", "gender=UNKNOWN,period=MORNING,status=PENDING,deleted=false");
    }

    @Test
    void toDataObject_shouldMapAllFields() {
        TestIo.input("gender", "MALE");
        TestIo.input("period", "AFTERNOON");

        RegistrationOrderDomainAggregate order = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("id-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "内科", "doctor-1", "李医生", "主治医师",
                "shift-1", LocalDate.of(2026, 3, 3), SlotPeriodDomainEnum.AFTERNOON, new BigDecimal("50.00"), "备注");
        order.restore(RegistrationStatusDomainEnum.COMPLETED, "WECHAT", LocalDateTime.of(2026, 8, 12, 11, 0),
                LocalDateTime.of(2026, 8, 12, 12, 0));
        order.setCreatedBy("user-1");
        order.setUpdatedBy("user-1");
        order.setDeleted(Boolean.FALSE);
        order.setDeletedBy("user-1");
        order.setCreatedAt(LocalDateTime.of(2026, 8, 12, 10, 0));
        order.setUpdatedAt(LocalDateTime.of(2026, 8, 12, 10, 0));
        order.setDeletedAt(LocalDateTime.of(2026, 8, 12, 12, 0));

        RegistrationOrderInfraDataObj dataObject = assembler.toDataObject(order);

        org.junit.jupiter.api.Assertions.assertEquals("id-1", dataObject.getId());
        org.junit.jupiter.api.Assertions
                .assertEquals("SN-1", dataObject.getSerialNo());
        org.junit.jupiter.api.Assertions.assertEquals("MALE", dataObject.getGender());
        org.junit.jupiter.api.Assertions.assertEquals("AFTERNOON", dataObject.getPeriod());
        org.junit.jupiter.api.Assertions.assertEquals("COMPLETED", dataObject.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("WECHAT", dataObject.getPayChannel());
        org.junit.jupiter.api.Assertions.assertNull(dataObject.getDeleted());

        TestIo.output("result", "id=" + dataObject.getId() + ", gender=" + dataObject.getGender() + ", period="
                + dataObject.getPeriod() + ", status=" + dataObject.getStatus());
    }

    @Test
    void toDataObject_shouldSetNullWhenEnumsAreNull() {
        TestIo.input("gender", "null");
        TestIo.input("period", "null");

        RegistrationOrderDomainAggregate order = new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj("id-1"), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", null, "dept-1", "内科", "doctor-1", "李医生", "主治医师", "shift-1",
                LocalDate.of(2026, 3, 3), null, new BigDecimal("50.00"), "备注");
        order.restore(RegistrationStatusDomainEnum.PENDING, null, null, null);

        RegistrationOrderInfraDataObj dataObject = assembler.toDataObject(order);

        org.junit.jupiter.api.Assertions
                .assertNull(dataObject.getGender());
        org.junit.jupiter.api.Assertions
                .assertNull(dataObject.getPeriod());
        org.junit.jupiter.api.Assertions.assertEquals("PENDING", dataObject.getStatus());

        TestIo.output("result", "gender=null,period=null,status=PENDING");
    }

}
