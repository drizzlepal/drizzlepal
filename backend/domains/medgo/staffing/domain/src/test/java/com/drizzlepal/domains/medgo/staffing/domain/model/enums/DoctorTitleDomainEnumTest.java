package com.drizzlepal.domains.medgo.staffing.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DoctorTitleDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveFourTitlesWithLabels() {
        DoctorTitleDomainEnum[] values = DoctorTitleDomainEnum.values();
        TestIo.input("enum", DoctorTitleDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(4, values.length);
        assertEquals(DoctorTitleDomainEnum.CHIEF, DoctorTitleDomainEnum.valueOf("CHIEF"));
        assertEquals(DoctorTitleDomainEnum.ASSOCIATE_CHIEF, DoctorTitleDomainEnum.valueOf("ASSOCIATE_CHIEF"));
        assertEquals(DoctorTitleDomainEnum.ATTENDING, DoctorTitleDomainEnum.valueOf("ATTENDING"));
        assertEquals(DoctorTitleDomainEnum.RESIDENT, DoctorTitleDomainEnum.valueOf("RESIDENT"));
        TestIo.output("chiefLabel", DoctorTitleDomainEnum.CHIEF.label());
        TestIo.output("residentLabel", DoctorTitleDomainEnum.RESIDENT.label());
        assertEquals("主任医师", DoctorTitleDomainEnum.CHIEF.label());
        assertEquals("住院医师", DoctorTitleDomainEnum.RESIDENT.label());
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> DoctorTitleDomainEnum.valueOf("INVALID"));
    }

}
