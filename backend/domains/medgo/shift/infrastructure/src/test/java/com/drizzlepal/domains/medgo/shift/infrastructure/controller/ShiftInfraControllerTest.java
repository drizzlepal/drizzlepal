package com.drizzlepal.domains.medgo.shift.infrastructure.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.shift.application.dto.ShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.service.ShiftAdminAppService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.response.PageInfraResult;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.response.ShiftInfraResult;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShiftInfraControllerTest {

    private static final String SHIFT_ID = "shift-1";
    private static final String DOCTOR_ID = "doctor-1";
    private static final String DEPT_ID = "dept-1";

    @Test
    void page_shouldReturnPageResult() {
        ShiftAdminAppService shiftAdminService = mock(ShiftAdminAppService.class);
        ShiftInfraController controller = new ShiftInfraController(shiftAdminService);
        ShiftAppDto dto = new ShiftAppDto(SHIFT_ID, DOCTOR_ID, "张三", DEPT_ID, "内科", LocalDate.of(2026, 8, 13),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("45.00"), 20, 3, 17, "OPEN");
        LocalDate date = LocalDate.of(2026, 8, 13);
        PageResult<ShiftAppDto> pageResult = new PageResult<>(List.of(dto), 1L, 1, 10);
        when(shiftAdminService.page(DOCTOR_ID, DEPT_ID, date, date, 1, 10)).thenReturn(pageResult);

        TestIo.input("doctorId", DOCTOR_ID);
        TestIo.input("page", 1);
        ResponseEntity<PageInfraResult<ShiftInfraResult>> response = controller.page(DOCTOR_ID, DEPT_ID, date, 1, 10);
        TestIo.output("total", response.getBody().getTotal());
        TestIo.output("statusCode", response.getStatusCode().value());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().getTotal());
        assertEquals(1, response.getBody().getPage());
        assertEquals(10, response.getBody().getSize());
        assertEquals(1, response.getBody().getRecords().size());
        ShiftInfraResult record = response.getBody().getRecords().get(0);
        assertEquals(SHIFT_ID, record.getId());
        assertEquals(DOCTOR_ID, record.getDoctorId());
        assertEquals("张三", record.getDoctorName());
        assertEquals(DEPT_ID, record.getDeptId());
        assertEquals("内科", record.getDeptName());
        assertEquals(LocalDate.of(2026, 8, 13), record.getDate());
        assertEquals(SlotPeriodDomainEnum.MORNING, record.getPeriod());
        assertEquals("08:00-12:00", record.getTimeRange());
        assertEquals(new BigDecimal("45.00"), record.getFee());
        assertEquals(20, record.getTotalQuota());
        assertEquals(3, record.getBookedQuota());
        assertEquals(17, record.getAvailableQuota());
        assertEquals("OPEN", record.getStatus());
    }
}
