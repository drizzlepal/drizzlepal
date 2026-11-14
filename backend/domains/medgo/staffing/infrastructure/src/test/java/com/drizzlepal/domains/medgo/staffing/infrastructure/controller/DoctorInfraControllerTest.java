package com.drizzlepal.domains.medgo.staffing.infrastructure.controller;

import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingQueryAppService;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DoctorInfraResult;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.PageInfraResult;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DoctorInfraControllerTest {

    @Test
    void shouldPageWithoutFilters() {
        StaffingQueryAppService service = mock(StaffingQueryAppService.class);
        DoctorAppDto dto = new DoctorAppDto("doctor-1", "dept-1", "心内科", "张三",
                DoctorTitleDomainEnum.CHIEF, "主任医师", List.of("心内科"), "intro",
                "avatar.jpg", new java.math.BigDecimal("4.5"), 10, true, "studio-1");
        when(service.listDoctors(null, null, null, 1, 10))
                .thenReturn(new PageResult<>(List.of(dto), 1, 1, 10));
        DoctorInfraController controller = new DoctorInfraController(service);
        TestIo.input("deptId", null);
        TestIo.input("keyword", null);
        ResponseEntity<PageInfraResult<DoctorInfraResult>> response = controller.page(null, null, null, 1, 10);
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().getTotal());
        assertEquals(1, response.getBody().getRecords().size());
        assertEquals("doctor-1", response.getBody().getRecords().get(0).getId());
        assertEquals("张三", response.getBody().getRecords().get(0).getName());
    }

    @Test
    void shouldPageWithFilters() {
        StaffingQueryAppService service = mock(StaffingQueryAppService.class);
        DoctorAppDto dto = new DoctorAppDto("doctor-1", "dept-1", "心内科", "张三",
                DoctorTitleDomainEnum.RESIDENT, "住院医师", List.of(), "intro",
                "avatar.jpg", java.math.BigDecimal.ZERO, 0, false, null);
        when(service.listDoctors("dept-1", "张", DoctorTitleDomainEnum.RESIDENT, 2, 20))
                .thenReturn(new PageResult<>(List.of(dto), 5, 2, 20));
        DoctorInfraController controller = new DoctorInfraController(service);
        TestIo.input("deptId", "dept-1");
        TestIo.input("keyword", "张");
        TestIo.input("title", DoctorTitleDomainEnum.RESIDENT);
        ResponseEntity<PageInfraResult<DoctorInfraResult>> response =
                controller.page("dept-1", "张", DoctorTitleDomainEnum.RESIDENT, 2, 20);
        TestIo.output("total", response.getBody().getTotal());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(5, response.getBody().getTotal());
        assertEquals(2, response.getBody().getPage());
        assertEquals(20, response.getBody().getSize());
        assertEquals(DoctorTitleDomainEnum.RESIDENT.name(), response.getBody().getRecords().get(0).getTitle());
    }

    @Test
    void shouldFindById() {
        StaffingQueryAppService service = mock(StaffingQueryAppService.class);
        DoctorAppDto dto = new DoctorAppDto("doctor-1", "dept-1", "心内科", "张三",
                DoctorTitleDomainEnum.ATTENDING, "主治医师", List.of("心内科"), "intro",
                "avatar.jpg", java.math.BigDecimal.ZERO, 0, true, null);
        when(service.getDoctor("doctor-1")).thenReturn(dto);
        DoctorInfraController controller = new DoctorInfraController(service);
        TestIo.input("id", "doctor-1");
        ResponseEntity<DoctorInfraResult> response = controller.findById("doctor-1");
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("doctor-1", response.getBody().getId());
        assertEquals("张三", response.getBody().getName());
        assertEquals("心内科", response.getBody().getDeptName());
    }

}
