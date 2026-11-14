package com.drizzlepal.domains.medgo.staffing.infrastructure.assembler;

import java.math.BigDecimal;
import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DoctorInfraDataObj;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DoctorInfraAssemblerTest {

    @Test
    void shouldReturnNullWhenToDomainDataObjectIsNull() {
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        TestIo.input("dataObject", null);
        TestIo.output("domain", assembler.toDomain(null));
        assertNull(assembler.toDomain(null));
    }

    @Test
    void shouldToDomainWithNulls() {
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setTitle(null);
        dataObject.setSkills(null);
        dataObject.setIntro(null);
        dataObject.setAvatar(null);
        dataObject.setRating(null);
        dataObject.setBrowseCount(null);
        dataObject.setAccepting(null);
        dataObject.setStudioId(null);
        TestIo.input("id", "doctor-1");
        TestIo.input("name", "张三");
        DoctorDomainAggregate doctor = assembler.toDomain(dataObject);
        TestIo.output("title", doctor.getTitle());
        assertEquals("doctor-1", doctor.getId().getValue());
        assertEquals("dept-1", doctor.getDeptId());
        assertEquals("张三", doctor.getName());
        assertEquals(DoctorTitleDomainEnum.ATTENDING, doctor.getTitle());
        assertTrue(doctor.getSkills().isEmpty());
        assertEquals(0, doctor.getBrowseCount());
        assertFalse(doctor.isAccepting());
        assertNull(doctor.getStudioId());
        assertEquals(BigDecimal.ZERO, doctor.getRating());
    }

    @Test
    void shouldToDomainWithValuesAndInvalidTitle() {
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setTitle("INVALID_TITLE");
        dataObject.setSkills("心内科, 冠心病");
        dataObject.setRating(new BigDecimal("4.5"));
        dataObject.setBrowseCount(10);
        dataObject.setAccepting(Boolean.TRUE);
        dataObject.setStudioId("studio-1");
        TestIo.input("title", "INVALID_TITLE");
        TestIo.output("title", assembler.toDomain(dataObject).getTitle());
        DoctorDomainAggregate doctor = assembler.toDomain(dataObject);
        assertEquals(DoctorTitleDomainEnum.ATTENDING, doctor.getTitle());
        assertEquals(List.of("心内科", "冠心病"), doctor.getSkills());
        assertEquals(new BigDecimal("4.5"), doctor.getRating());
        assertEquals(10, doctor.getBrowseCount());
        assertTrue(doctor.isAccepting());
        assertEquals("studio-1", doctor.getStudioId());
    }

    @Test
    void shouldToDomainWithValidTitle() {
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setTitle("RESIDENT");
        dataObject.setSkills("");
        dataObject.setAccepting(Boolean.FALSE);
        TestIo.input("title", "RESIDENT");
        DoctorDomainAggregate doctor = assembler.toDomain(dataObject);
        TestIo.output("title", doctor.getTitle());
        assertEquals(DoctorTitleDomainEnum.RESIDENT, doctor.getTitle());
        assertTrue(doctor.getSkills().isEmpty());
        assertFalse(doctor.isAccepting());
    }

    @Test
    void shouldToDataObject() {
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj("doctor-1"), "dept-1", "张三", DoctorTitleDomainEnum.CHIEF,
                List.of("心内科"), "intro", "avatar", true, "studio-1");
        TestIo.input("id", "doctor-1");
        TestIo.input("title", doctor.getTitle().name());
        DoctorInfraDataObj dataObject = assembler.toDataObject(doctor);
        TestIo.output("name", dataObject.getName());
        assertEquals("doctor-1", dataObject.getId());
        assertEquals("dept-1", dataObject.getDeptId());
        assertEquals("张三", dataObject.getName());
        assertEquals(DoctorTitleDomainEnum.CHIEF.name(), dataObject.getTitle());
        assertEquals("心内科", dataObject.getSkills());
        assertTrue(Boolean.TRUE.equals(dataObject.getAccepting()));
        assertEquals("studio-1", dataObject.getStudioId());
    }

    @Test
    void shouldToResultFromDomainAndDataObject() {
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj("doctor-1"), "dept-1", "张三", DoctorTitleDomainEnum.CHIEF,
                List.of("心内科"), "intro", "avatar", true, "studio-1");
        doctor.updateRating(new BigDecimal("4.5"));
        doctor.restoreBrowseCount(10);
        TestIo.input("id", "doctor-1");
        com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto r1 =
                assembler.toResult(doctor, "心内科");
        TestIo.output("deptName", r1.getDeptName());
        assertEquals("doctor-1", r1.getId());
        assertEquals("心内科", r1.getDeptName());
        assertEquals("主任医师", r1.getTitleLabel());

        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-2");
        dataObject.setDeptId("dept-2");
        dataObject.setName("李四");
        dataObject.setTitle(null);
        dataObject.setSkills(null);
        dataObject.setRating(null);
        dataObject.setBrowseCount(null);
        dataObject.setAccepting(null);
        com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto r2 =
                assembler.toResult(dataObject, "外科");
        TestIo.input("rating", null);
        TestIo.output("rating", r2.getRating());
        assertEquals("doctor-2", r2.getId());
        assertEquals("外科", r2.getDeptName());
        assertEquals(DoctorTitleDomainEnum.ATTENDING, r2.getTitle());
        assertEquals("主治医师", r2.getTitleLabel());
        assertTrue(r2.getSkills().isEmpty());
        assertEquals(BigDecimal.ZERO, r2.getRating());
        assertEquals(0, r2.getBrowseCount());
        assertFalse(r2.isAccepting());
    }

}
