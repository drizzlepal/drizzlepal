package com.drizzlepal.domains.medgo.shift.infrastructure.assembler;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject.DoctorShiftInfraDataObj;

import static org.junit.jupiter.api.Assertions.*;

class DoctorShiftInfraAssemblerTest {

    private static final String SHIFT_ID = "shift-1";
    private static final String DOCTOR_ID = "doctor-1";
    private static final String DEPT_ID = "dept-1";

    private DoctorShiftInfraDataObj newDataObject() {
        DoctorShiftInfraDataObj dataObject = new DoctorShiftInfraDataObj();
        dataObject.setId(SHIFT_ID);
        dataObject.setDoctorId(DOCTOR_ID);
        dataObject.setDeptId(DEPT_ID);
        dataObject.setShiftDate(LocalDate.of(2026, 8, 13));
        dataObject.setPeriod("MORNING");
        dataObject.setTimeRange("08:00-12:00");
        dataObject.setFee(new BigDecimal("45.00"));
        dataObject.setTotalQuota(20);
        dataObject.setBookedQuota(3);
        dataObject.setStatus("OPEN");
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-2");
        dataObject.setDeletedBy("operator-3");
        dataObject.setCreatedAt(LocalDateTime.of(2026, 8, 12, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));
        dataObject.setDeletedAt(LocalDateTime.of(2026, 8, 13, 12, 0));
        dataObject.setDeleted(Boolean.FALSE);
        return dataObject;
    }

    @Test
    void toDomain_shouldReturnNullWhenDataObjectIsNull() {
        DoctorShiftInfraAssembler assembler = new DoctorShiftInfraAssembler();

        TestIo.input("dataObject", "null");
        DoctorShiftDomainAggregate result = assembler.toDomain(null);
        TestIo.output("result", result == null ? "null" : result.getId().getValue());

        assertNull(result);
    }

    @Test
    void toDomain_shouldMapAllFields() {
        DoctorShiftInfraAssembler assembler = new DoctorShiftInfraAssembler();

        TestIo.input("id", SHIFT_ID);
        DoctorShiftDomainAggregate shift = assembler.toDomain(newDataObject());
        TestIo.output("doctorId", shift.getDoctorId());

        assertNotNull(shift);
        assertEquals(SHIFT_ID, shift.getId().getValue());
        assertEquals(DOCTOR_ID, shift.getDoctorId());
        assertEquals(DEPT_ID, shift.getDeptId());
        assertEquals(LocalDate.of(2026, 8, 13), shift.getDate());
        assertEquals(SlotPeriodDomainEnum.MORNING, shift.getPeriod());
        assertEquals("08:00-12:00", shift.getTimeRange());
        assertEquals(new BigDecimal("45.00"), shift.getFee());
        assertEquals(20, shift.getTotalQuota());
        assertEquals(3, shift.getBookedQuota());
        assertEquals(17, shift.getAvailableQuota());
        assertEquals(ShiftStatusDomainEnum.OPEN, shift.getStatus());
        assertEquals("operator-1", shift.getCreatedBy());
        assertEquals("operator-2", shift.getUpdatedBy());
        assertEquals("operator-3", shift.getDeletedBy());
        assertFalse(shift.isDeleted());
    }

    @Test
    void toDomain_shouldUseDefaultsWhenPeriodOrStatusIsInvalid() {
        DoctorShiftInfraAssembler assembler = new DoctorShiftInfraAssembler();
        DoctorShiftInfraDataObj dataObject = newDataObject();
        dataObject.setPeriod("WRONG_PERIOD");
        dataObject.setStatus("WRONG_STATUS");
        dataObject.setBookedQuota(null);
        dataObject.setTotalQuota(null);

        TestIo.input("period", dataObject.getPeriod());
        DoctorShiftDomainAggregate shift = assembler.toDomain(dataObject);
        TestIo.output("status", shift.getStatus().name());

        assertEquals(SlotPeriodDomainEnum.MORNING, shift.getPeriod());
        assertEquals(ShiftStatusDomainEnum.OPEN, shift.getStatus());
        assertEquals(0, shift.getTotalQuota());
        assertEquals(0, shift.getBookedQuota());
    }

    @Test
    void toDomain_shouldUseDefaultsWhenPeriodOrStatusIsBlank() {
        DoctorShiftInfraAssembler assembler = new DoctorShiftInfraAssembler();
        DoctorShiftInfraDataObj dataObject = newDataObject();
        dataObject.setPeriod("");
        dataObject.setStatus(null);

        TestIo.input("period", dataObject.getPeriod());
        DoctorShiftDomainAggregate shift = assembler.toDomain(dataObject);
        TestIo.output("status", shift.getStatus().name());

        assertEquals(SlotPeriodDomainEnum.MORNING, shift.getPeriod());
        assertEquals(ShiftStatusDomainEnum.OPEN, shift.getStatus());
    }

    @Test
    void toDataObject_shouldMapAllFields() {
        DoctorShiftInfraAssembler assembler = new DoctorShiftInfraAssembler();
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj(SHIFT_ID), DOCTOR_ID, DEPT_ID,
                LocalDate.of(2026, 8, 13), SlotPeriodDomainEnum.AFTERNOON, "14:00-18:00",
                new BigDecimal("55.50"), 10);
        shift.restore(2, ShiftStatusDomainEnum.CLOSED);
        shift.setCreatedBy("operator-1");

        TestIo.input("shiftId", shift.getId().getValue());
        DoctorShiftInfraDataObj dataObject = assembler.toDataObject(shift);
        TestIo.output("period", dataObject.getPeriod());

        assertNotNull(dataObject);
        assertEquals(SHIFT_ID, dataObject.getId());
        assertEquals(DOCTOR_ID, dataObject.getDoctorId());
        assertEquals(DEPT_ID, dataObject.getDeptId());
        assertEquals(LocalDate.of(2026, 8, 13), dataObject.getShiftDate());
        assertEquals("AFTERNOON", dataObject.getPeriod());
        assertEquals("14:00-18:00", dataObject.getTimeRange());
        assertEquals(new BigDecimal("55.50"), dataObject.getFee());
        assertEquals(10, dataObject.getTotalQuota());
        assertEquals(2, dataObject.getBookedQuota());
        assertEquals("CLOSED", dataObject.getStatus());
    }
}
