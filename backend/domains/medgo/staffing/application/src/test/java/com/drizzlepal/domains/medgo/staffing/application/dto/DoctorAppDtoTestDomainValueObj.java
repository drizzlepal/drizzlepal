package com.drizzlepal.domains.medgo.staffing.application.dto;

import java.math.BigDecimal;
import java.util.List;

import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DoctorAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        DoctorAppDto dto = new DoctorAppDto("doctor-1", "dept-1", "心内科", "张三",
                DoctorTitleDomainEnum.CHIEF, "主治医师", List.of("心内科"), "擅长",
                "avatar.jpg", new BigDecimal("4.5"), 10, true, "studio-1");
        TestIo.input("id", "doctor-1");
        TestIo.output("name", dto.getName());
        assertEquals("doctor-1", dto.getId());
        assertEquals("dept-1", dto.getDeptId());
        assertEquals("心内科", dto.getDeptName());
        assertEquals("张三", dto.getName());
        assertEquals(DoctorTitleDomainEnum.CHIEF, dto.getTitle());
        assertEquals("主治医师", dto.getTitleLabel());
        assertEquals(List.of("心内科"), dto.getSkills());
        assertEquals("擅长", dto.getIntro());
        assertEquals("avatar.jpg", dto.getAvatar());
        assertEquals(new BigDecimal("4.5"), dto.getRating());
        assertEquals(10, dto.getBrowseCount());
        assertTrue(dto.isAccepting());
        assertEquals("studio-1", dto.getStudioId());
    }

}
