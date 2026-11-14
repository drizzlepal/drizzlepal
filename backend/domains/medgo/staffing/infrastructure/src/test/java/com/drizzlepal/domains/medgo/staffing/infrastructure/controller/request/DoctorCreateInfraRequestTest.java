package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DoctorCreateInfraRequestTest {

    @Test
    void shouldSetAndGetAllFields() {
        DoctorCreateInfraRequest request = new DoctorCreateInfraRequest();
        TestIo.input("deptId", "dept-1");
        TestIo.input("name", "张三");
        TestIo.input("title", DoctorTitleDomainEnum.CHIEF);
        TestIo.input("skills", List.of("心内科"));
        TestIo.input("intro", "intro");
        TestIo.input("avatar", "avatar.jpg");
        TestIo.input("accepting", true);
        TestIo.input("studioId", "studio-1");
        request.setDeptId("dept-1");
        request.setName("张三");
        request.setTitle(DoctorTitleDomainEnum.CHIEF);
        request.setSkills(List.of("心内科"));
        request.setIntro("intro");
        request.setAvatar("avatar.jpg");
        request.setAccepting(true);
        request.setStudioId("studio-1");
        TestIo.output("name", request.getName());
        assertEquals("dept-1", request.getDeptId());
        assertEquals("张三", request.getName());
        assertEquals(DoctorTitleDomainEnum.CHIEF, request.getTitle());
        assertEquals(List.of("心内科"), request.getSkills());
        assertEquals("intro", request.getIntro());
        assertEquals("avatar.jpg", request.getAvatar());
        assertTrue(request.isAccepting());
        assertEquals("studio-1", request.getStudioId());
    }

    @Test
    void shouldDefaultAcceptingFalse() {
        DoctorCreateInfraRequest request = new DoctorCreateInfraRequest();
        TestIo.input("accepting", false);
        TestIo.output("accepting", request.isAccepting());
        assertFalse(request.isAccepting());
    }


}
