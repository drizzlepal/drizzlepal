package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response;

import java.math.BigDecimal;
import java.util.List;

import com.drizzlepal.commons.test.TestIo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DoctorInfraResultTest {

    @Test
    void shouldConstructAndGet() {
        DoctorInfraResult result = new DoctorInfraResult("doctor-1", "dept-1", "心内科", "张三", "CHIEF", "主任医师",
                List.of("心内科"), "intro", "avatar.jpg", new BigDecimal("4.5"), 10, true, "studio-1");
        TestIo.input("id", "doctor-1");
        TestIo.input("name", "张三");
        TestIo.input("rating", new BigDecimal("4.5"));
        TestIo.input("accepting", true);
        assertEquals("doctor-1", result.getId());
        assertEquals("dept-1", result.getDeptId());
        assertEquals("心内科", result.getDeptName());
        TestIo.output("name", result.getName());
        assertEquals("张三", result.getName());
        assertEquals("CHIEF", result.getTitle());
        assertEquals("主任医师", result.getTitleLabel());
        assertEquals(List.of("心内科"), result.getSkills());
        assertEquals("intro", result.getIntro());
        assertEquals("avatar.jpg", result.getAvatar());
        assertEquals(new BigDecimal("4.5"), result.getRating());
        assertEquals(10, result.getBrowseCount());
        assertTrue(result.isAccepting());
        assertEquals("studio-1", result.getStudioId());
    }

}
