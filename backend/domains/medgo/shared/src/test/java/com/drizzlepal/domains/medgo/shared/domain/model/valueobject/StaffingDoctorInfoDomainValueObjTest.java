package com.drizzlepal.domains.medgo.shared.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class StaffingDoctorInfoDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        StaffingDoctorInfoDomainValueObj doctor = new StaffingDoctorInfoDomainValueObj(
                "doctor-1", "dept-1", "心内科", "张三", "主治医师", "擅长心脏病", true);
        TestIo.input("id", doctor.getId());
        TestIo.output("name", doctor.getName());
        assertEquals("doctor-1", doctor.getId());
        assertEquals("dept-1", doctor.getDeptId());
        assertEquals("心内科", doctor.getDeptName());
        assertEquals("张三", doctor.getName());
        assertEquals("主治医师", doctor.getTitle());
        assertEquals("擅长心脏病", doctor.getIntro());
        assertTrue(doctor.isAccepting());
    }

    @Test
    void shouldSupportNonAcceptingDoctor() {
        StaffingDoctorInfoDomainValueObj doctor = new StaffingDoctorInfoDomainValueObj(
                "doctor-2", "dept-2", "外科", "李四", "住院医师", "擅长骨科", false);
        TestIo.input("id", "doctor-2");
        TestIo.output("accepting", doctor.isAccepting());
        assertFalse(doctor.isAccepting());
    }

}
