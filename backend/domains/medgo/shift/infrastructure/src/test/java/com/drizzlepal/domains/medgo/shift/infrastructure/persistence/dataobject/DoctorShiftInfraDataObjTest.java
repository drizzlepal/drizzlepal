package com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DoctorShiftInfraDataObjTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        DoctorShiftInfraDataObj dataObject = new DoctorShiftInfraDataObj();
        String id = "shift-1";
        String doctorId = "doctor-1";
        String deptId = "dept-1";
        LocalDate shiftDate = LocalDate.of(2026, 8, 13);
        String period = "MORNING";
        String timeRange = "08:00-12:00";
        BigDecimal fee = new BigDecimal("45.00");
        Integer totalQuota = 20;
        Integer bookedQuota = 3;
        String status = "OPEN";
        String createdBy = "operator-1";
        String updatedBy = "operator-2";
        String deletedBy = "operator-3";
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 8, 12, 11, 0);
        LocalDateTime deletedAt = LocalDateTime.of(2026, 8, 13, 12, 0);
        Boolean deleted = Boolean.TRUE;

        TestIo.input("id", id);
        TestIo.input("doctorId", doctorId);
        TestIo.input("deptId", deptId);
        TestIo.input("shiftDate", shiftDate);
        TestIo.input("period", period);
        TestIo.input("timeRange", timeRange);
        TestIo.input("fee", fee);
        TestIo.input("totalQuota", totalQuota);
        TestIo.input("bookedQuota", bookedQuota);
        TestIo.input("status", status);
        dataObject.setId(id);
        dataObject.setDoctorId(doctorId);
        dataObject.setDeptId(deptId);
        dataObject.setShiftDate(shiftDate);
        dataObject.setPeriod(period);
        dataObject.setTimeRange(timeRange);
        dataObject.setFee(fee);
        dataObject.setTotalQuota(totalQuota);
        dataObject.setBookedQuota(bookedQuota);
        dataObject.setStatus(status);
        dataObject.setCreatedBy(createdBy);
        dataObject.setUpdatedBy(updatedBy);
        dataObject.setDeletedBy(deletedBy);
        dataObject.setDeleted(deleted);
        dataObject.setCreatedAt(createdAt);
        dataObject.setUpdatedAt(updatedAt);
        dataObject.setDeletedAt(deletedAt);

        TestIo.output("id", dataObject.getId());
        TestIo.output("doctorId", dataObject.getDoctorId());
        TestIo.output("deptId", dataObject.getDeptId());
        TestIo.output("shiftDate", dataObject.getShiftDate());
        TestIo.output("period", dataObject.getPeriod());
        TestIo.output("timeRange", dataObject.getTimeRange());
        TestIo.output("fee", dataObject.getFee());
        TestIo.output("totalQuota", dataObject.getTotalQuota());
        TestIo.output("bookedQuota", dataObject.getBookedQuota());
        TestIo.output("status", dataObject.getStatus());
        TestIo.output("createdBy", dataObject.getCreatedBy());
        TestIo.output("updatedBy", dataObject.getUpdatedBy());
        TestIo.output("deletedBy", dataObject.getDeletedBy());
        TestIo.output("deleted", dataObject.getDeleted());
        TestIo.output("createdAt", dataObject.getCreatedAt());
        TestIo.output("updatedAt", dataObject.getUpdatedAt());
        TestIo.output("deletedAt", dataObject.getDeletedAt());

        assertEquals(id, dataObject.getId());
        assertEquals(doctorId, dataObject.getDoctorId());
        assertEquals(deptId, dataObject.getDeptId());
        assertEquals(shiftDate, dataObject.getShiftDate());
        assertEquals(period, dataObject.getPeriod());
        assertEquals(timeRange, dataObject.getTimeRange());
        assertEquals(fee, dataObject.getFee());
        assertEquals(totalQuota, dataObject.getTotalQuota());
        assertEquals(bookedQuota, dataObject.getBookedQuota());
        assertEquals(status, dataObject.getStatus());
        assertEquals(createdBy, dataObject.getCreatedBy());
        assertEquals(updatedBy, dataObject.getUpdatedBy());
        assertEquals(deletedBy, dataObject.getDeletedBy());
        assertTrue(dataObject.getDeleted());
        assertEquals(createdAt, dataObject.getCreatedAt());
        assertEquals(updatedAt, dataObject.getUpdatedAt());
        assertEquals(deletedAt, dataObject.getDeletedAt());
    }
}
