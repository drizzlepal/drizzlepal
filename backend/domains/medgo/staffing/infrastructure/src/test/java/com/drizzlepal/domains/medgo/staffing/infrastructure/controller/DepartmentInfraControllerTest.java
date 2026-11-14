package com.drizzlepal.domains.medgo.staffing.infrastructure.controller;

import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingQueryAppService;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DepartmentInfraAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DepartmentInfraResult;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DepartmentInfraControllerTest {

    @Test
    void shouldListAll() {
        StaffingQueryAppService service = mock(StaffingQueryAppService.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        DepartmentAppDto dto = new DepartmentAppDto("dept-1", "心内科", "心内", "心血管内科", 1);
        when(service.listDepartments(1, 500))
                .thenReturn(new PageResult<>(List.of(dto), 1, 1, 500));
        DepartmentInfraController controller = new DepartmentInfraController(service, assembler);
        TestIo.input("page", 1);
        TestIo.input("size", 500);
        ResponseEntity<List<DepartmentInfraResult>> response = controller.listAll();
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        assertEquals("dept-1", response.getBody().get(0).getId());
        assertEquals("心内科", response.getBody().get(0).getName());
    }

}
