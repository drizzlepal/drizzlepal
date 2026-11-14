package com.drizzlepal.domains.medgo.staffing.domain.model.aggregate;

import java.math.BigDecimal;
import java.util.List;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DoctorAggregateTest implements DomainAggregate {

    @Test
    void shouldConstructWithDefaults() {
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj("doctor-1"), "dept-1", "张三", null,
                List.of("心内科", "  ", "心内科"), "擅长", "avatar.jpg", true, "studio-1");
        TestIo.input("id", "doctor-1");
        TestIo.output("title", doctor.getTitle().name());
        TestIo.output("accepting", doctor.isAccepting());
        assertEquals("dept-1", doctor.getDeptId());
        assertEquals("张三", doctor.getName());
        assertEquals(DoctorTitleDomainEnum.ATTENDING, doctor.getTitle());
        assertEquals(List.of("心内科"), doctor.getSkills());
        assertEquals("擅长", doctor.getIntro());
        assertEquals("avatar.jpg", doctor.getAvatar());
        assertTrue(doctor.isAccepting());
        assertEquals("studio-1", doctor.getStudioId());
        assertEquals(BigDecimal.ZERO, doctor.getRating());
        assertEquals(0, doctor.getBrowseCount());
    }

    @Test
    void shouldRejectBlankDeptIdAndName() {
        TestIo.input("deptId", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new DoctorDomainAggregate(new DoctorIdDomainValueObj("doctor-1"), "   ", "张三", null, null, null,
                        null, true, null));
        assertThrows(IllegalArgumentException.class,
                () -> new DoctorDomainAggregate(new DoctorIdDomainValueObj("doctor-1"), "dept-1", "   ", null, null,
                        null, null, true, null));
    }

    @Test
    void shouldUpdateProfileAndFlags() {
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj("doctor-1"), "dept-1", "张三", DoctorTitleDomainEnum.CHIEF,
                List.of("心内科"), "擅长", "avatar.jpg", true, "studio-1");
        doctor.updateProfile("张三主任", DoctorTitleDomainEnum.ASSOCIATE_CHIEF, List.of("心内科", "介入"), "新简介",
                "avatar2.jpg", "studio-2");
        doctor.setAccepting(false);
        doctor.incBrowseCount();
        doctor.incBrowseCount();
        TestIo.input("name", "张三主任");
        TestIo.output("accepting", doctor.isAccepting());
        TestIo.output("browseCount", doctor.getBrowseCount());
        assertEquals("张三主任", doctor.getName());
        assertEquals(DoctorTitleDomainEnum.ASSOCIATE_CHIEF, doctor.getTitle());
        assertEquals(List.of("心内科", "介入"), doctor.getSkills());
        assertEquals("新简介", doctor.getIntro());
        assertEquals("avatar2.jpg", doctor.getAvatar());
        assertEquals("studio-2", doctor.getStudioId());
        assertFalse(doctor.isAccepting());
        assertEquals(2, doctor.getBrowseCount());
    }

    @Test
    void shouldRestoreBrowseCountAndUpdateRating() {
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj("doctor-1"), "dept-1", "张三", null, null, null, null, true, null);
        doctor.restoreBrowseCount(-5);
        TestIo.output("browseCount", doctor.getBrowseCount());
        assertEquals(0, doctor.getBrowseCount());
        doctor.restoreBrowseCount(10);
        assertEquals(10, doctor.getBrowseCount());
        doctor.updateRating(new BigDecimal("4.5"));
        TestIo.output("rating", doctor.getRating());
        assertEquals(new BigDecimal("4.5"), doctor.getRating());
        assertThrows(IllegalArgumentException.class, () -> doctor.updateRating(null));
        assertThrows(IllegalArgumentException.class, () -> doctor.updateRating(new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class, () -> doctor.updateRating(new BigDecimal("6")));
    }

}
