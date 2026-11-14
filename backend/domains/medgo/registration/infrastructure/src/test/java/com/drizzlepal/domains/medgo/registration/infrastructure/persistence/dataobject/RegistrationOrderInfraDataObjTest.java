package com.drizzlepal.domains.medgo.registration.infrastructure.persistence.dataobject;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** {@link RegistrationOrderInfraDataObj} 全字段 getter/setter 覆盖。 */
class RegistrationOrderInfraDataObjTest {

    @Test
    void allGettersAndSetters_shouldCoverEveryField() {
        RegistrationOrderInfraDataObj dataObject = new RegistrationOrderInfraDataObj();
        LocalDateTime now = LocalDateTime.of(2026, 1, 2, 3, 4, 5);

        TestIo.input("serialNo", "SN-1");
        dataObject.setSerialNo("SN-1");
        dataObject.setSessionId("session-1");
        dataObject.setPatientName("张三");
        dataObject.setPatientPhone("13800000000");
        dataObject.setPatientIdCard("110101199001011234");
        dataObject.setGender("MALE");
        dataObject.setDeptId("dept-1");
        dataObject.setDeptName("内科");
        dataObject.setDoctorId("doctor-1");
        dataObject.setDoctorName("李医生");
        dataObject.setDoctorTitle("主治医师");
        dataObject.setShiftId("shift-1");
        dataObject.setShiftDate(LocalDate.of(2026, 3, 3));
        dataObject.setPeriod("MORNING");
        dataObject.setFee(new BigDecimal("50.00"));
        dataObject.setStatus("PENDING");
        dataObject.setPayChannel("WECHAT");
        dataObject.setRemark("备注");
        dataObject.setPaidAt(now);
        dataObject.setCancelledAt(now);
        dataObject.setId("id-1");
        dataObject.setDeleted(Boolean.FALSE);
        dataObject.setCreatedAt(now);
        dataObject.setUpdatedAt(now);
        dataObject.setDeletedAt(now);
        dataObject.setCreatedBy("user-1");
        dataObject.setUpdatedBy("user-1");
        dataObject.setDeletedBy("user-1");

        TestIo.output("data", "serialNo=" + dataObject.getSerialNo()
                + ", sessionId=" + dataObject.getSessionId()
                + ", patientName=" + dataObject.getPatientName()
                + ", patientPhone=" + dataObject.getPatientPhone()
                + ", patientIdCard=" + dataObject.getPatientIdCard()
                + ", gender=" + dataObject.getGender()
                + ", deptId=" + dataObject.getDeptId()
                + ", deptName=" + dataObject.getDeptName()
                + ", doctorId=" + dataObject.getDoctorId()
                + ", doctorName=" + dataObject.getDoctorName()
                + ", doctorTitle=" + dataObject.getDoctorTitle()
                + ", shiftId=" + dataObject.getShiftId()
                + ", shiftDate=" + dataObject.getShiftDate()
                + ", period=" + dataObject.getPeriod()
                + ", fee=" + dataObject.getFee()
                + ", status=" + dataObject.getStatus()
                + ", payChannel=" + dataObject.getPayChannel()
                + ", remark=" + dataObject.getRemark()
                + ", paidAt=" + dataObject.getPaidAt()
                + ", cancelledAt=" + dataObject.getCancelledAt()
                + ", id=" + dataObject.getId()
                + ", deleted=" + dataObject.getDeleted()
                + ", createdAt=" + dataObject.getCreatedAt()
                + ", updatedAt=" + dataObject.getUpdatedAt()
                + ", deletedAt=" + dataObject.getDeletedAt()
                + ", createdBy=" + dataObject.getCreatedBy()
                + ", updatedBy=" + dataObject.getUpdatedBy()
                + ", deletedBy=" + dataObject.getDeletedBy());

        org.junit.jupiter.api.Assertions.assertEquals("SN-1", dataObject.getSerialNo());
        org.junit.jupiter.api.Assertions.assertEquals("session-1", dataObject.getSessionId());
        org.junit.jupiter.api.Assertions.assertEquals("张三", dataObject.getPatientName());
        org.junit.jupiter.api.Assertions.assertEquals("13800000000", dataObject.getPatientPhone());
        org.junit.jupiter.api.Assertions.assertEquals("110101199001011234", dataObject.getPatientIdCard());
        org.junit.jupiter.api.Assertions.assertEquals("MALE", dataObject.getGender());
        org.junit.jupiter.api.Assertions.assertEquals("dept-1", dataObject.getDeptId());
        org.junit.jupiter.api.Assertions.assertEquals("内科", dataObject.getDeptName());
        org.junit.jupiter.api.Assertions.assertEquals("doctor-1", dataObject.getDoctorId());
        org.junit.jupiter.api.Assertions.assertEquals("李医生", dataObject.getDoctorName());
        org.junit.jupiter.api.Assertions.assertEquals("主治医师", dataObject.getDoctorTitle());
        org.junit.jupiter.api.Assertions.assertEquals("shift-1", dataObject.getShiftId());
        org.junit.jupiter.api.Assertions.assertEquals(LocalDate.of(2026, 3, 3), dataObject.getShiftDate());
        org.junit.jupiter.api.Assertions.assertEquals("MORNING", dataObject.getPeriod());
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("50.00"), dataObject.getFee());
        org.junit.jupiter.api.Assertions.assertEquals("PENDING", dataObject.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("WECHAT", dataObject.getPayChannel());
        org.junit.jupiter.api.Assertions.assertEquals("备注", dataObject.getRemark());
        org.junit.jupiter.api.Assertions.assertEquals(now, dataObject.getPaidAt());
        org.junit.jupiter.api.Assertions.assertEquals(now, dataObject.getCancelledAt());
        org.junit.jupiter.api.Assertions.assertEquals("id-1", dataObject.getId());
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.FALSE, dataObject.getDeleted());
        org.junit.jupiter.api.Assertions.assertEquals(now, dataObject.getCreatedAt());
        org.junit.jupiter.api.Assertions.assertEquals(now, dataObject.getUpdatedAt());
        org.junit.jupiter.api.Assertions.assertEquals(now, dataObject.getDeletedAt());
        org.junit.jupiter.api.Assertions.assertEquals("user-1", dataObject.getCreatedBy());
        org.junit.jupiter.api.Assertions.assertEquals("user-1", dataObject.getUpdatedBy());
        org.junit.jupiter.api.Assertions.assertEquals("user-1", dataObject.getDeletedBy());
    }

}
