package com.drizzlepal.domains.medgo.shift.infrastructure.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.medgo.shift.application.dto.GenerateShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.ShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.UpdateShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.service.ShiftAdminAppService;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.request.ShiftGenerateInfraRequest;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.request.ShiftUpdateInfraRequest;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.response.ShiftGenerateInfraResult;
import com.drizzlepal.domains.medgo.shift.infrastructure.controller.response.ShiftInfraResult;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class ShiftAdminInfraControllerTest {

    private static final String SHIFT_ID = "shift-1";
    private static final String DOCTOR_ID = "doctor-1";
    private static final String DEPT_ID = "dept-1";

    private ShiftGenerateInfraRequest newGenerateRequest() {
        ShiftGenerateInfraRequest request = new ShiftGenerateInfraRequest();
        request.setDoctorId(DOCTOR_ID);
        request.setStartDate(LocalDate.of(2026, 8, 13));
        request.setDays(2);
        request.setPeriods(List.of(SlotPeriodDomainEnum.MORNING, SlotPeriodDomainEnum.AFTERNOON));
        request.setTimeRange("08:00-12:00");
        request.setFee(new BigDecimal("45.00"));
        request.setTotalQuota(20);
        return request;
    }

    private ShiftUpdateInfraRequest newUpdateRequest() {
        ShiftUpdateInfraRequest request = new ShiftUpdateInfraRequest();
        request.setTimeRange("09:00-13:00");
        request.setFee(new BigDecimal("50.00"));
        request.setTotalQuota(25);
        return request;
    }

    @Test
    void generate_shouldReturnCreatedCount() {
        ShiftAdminAppService shiftAdminService = mock(ShiftAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("operator-1"));
        ShiftAdminInfraController controller = new ShiftAdminInfraController(shiftAdminService, tokenContextProvider);
        when(shiftAdminService.generate(any(GenerateShiftAppDto.class))).thenReturn(3);

        TestIo.input("doctorId", DOCTOR_ID);
        ResponseEntity<ShiftGenerateInfraResult> response = controller.generate(newGenerateRequest());
        TestIo.output("created", response.getBody().getCreated());
        TestIo.output("statusCode", response.getStatusCode().value());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(3, response.getBody().getCreated());
        verify(shiftAdminService).generate(argThat(command -> DOCTOR_ID.equals(command.getDoctorId())
                && command.getDays() == 2 && command.getTotalQuota() == 20));
    }

    @Test
    void generate_shouldThrowWhenNoOperator() {
        ShiftAdminAppService shiftAdminService = mock(ShiftAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        ShiftAdminInfraController controller = new ShiftAdminInfraController(shiftAdminService, tokenContextProvider);

        TestIo.input("userId", "absent");
        TestIo.output("thrown", "AccessDeniedException");
        assertThrows(AccessDeniedException.class, () -> controller.generate(newGenerateRequest()));
    }

    @Test
    void page_shouldReturnPageResult() {
        ShiftAdminAppService shiftAdminService = mock(ShiftAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("operator-1"));
        ShiftAdminInfraController controller = new ShiftAdminInfraController(shiftAdminService, tokenContextProvider);
        ShiftAppDto dto = new ShiftAppDto(SHIFT_ID, DOCTOR_ID, "张三", DEPT_ID, "内科", LocalDate.of(2026, 8, 13),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("45.00"), 20, 3, 17, "OPEN");
        com.drizzlepal.domains.common.domain.repository.PageResult<ShiftAppDto> pageResult =
                new com.drizzlepal.domains.common.domain.repository.PageResult<>(List.of(dto), 1L, 1, 20);
        when(shiftAdminService.page(DOCTOR_ID, DEPT_ID, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), 1, 20))
                .thenReturn(pageResult);

        TestIo.input("doctorId", DOCTOR_ID);
        ResponseEntity<com.drizzlepal.domains.medgo.shift.infrastructure.controller.response.PageInfraResult<ShiftInfraResult>> response =
                controller.page(DOCTOR_ID, DEPT_ID, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), 1, 20);
        TestIo.output("total", response.getBody().getTotal());
        TestIo.output("statusCode", response.getStatusCode().value());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1L, response.getBody().getTotal());
        assertEquals(1, response.getBody().getRecords().size());
        assertEquals(SHIFT_ID, response.getBody().getRecords().get(0).getId());
    }

    @Test
    void update_shouldReturnUpdatedResult() {
        ShiftAdminAppService shiftAdminService = mock(ShiftAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("operator-1"));
        ShiftAdminInfraController controller = new ShiftAdminInfraController(shiftAdminService, tokenContextProvider);
        ShiftAppDto dto = new ShiftAppDto(SHIFT_ID, DOCTOR_ID, "张三", DEPT_ID, "内科", LocalDate.of(2026, 8, 13),
                SlotPeriodDomainEnum.MORNING, "09:00-13:00", new BigDecimal("50.00"), 25, 3, 22, "OPEN");
        when(shiftAdminService.update(any(UpdateShiftAppDto.class))).thenReturn(dto);

        TestIo.input("shiftId", SHIFT_ID);
        ResponseEntity<ShiftInfraResult> response = controller.update(SHIFT_ID, newUpdateRequest());
        TestIo.output("fee", response.getBody().getFee());
        TestIo.output("statusCode", response.getStatusCode().value());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(new BigDecimal("50.00"), response.getBody().getFee());
        assertEquals(25, response.getBody().getTotalQuota());
        verify(shiftAdminService).update(argThat(command -> SHIFT_ID.equals(command.getId())
                && command.getTotalQuota() == 25));
    }

    @Test
    void close_shouldReturnClosedResult() {
        ShiftAdminAppService shiftAdminService = mock(ShiftAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("operator-1"));
        ShiftAdminInfraController controller = new ShiftAdminInfraController(shiftAdminService, tokenContextProvider);
        ShiftAppDto dto = new ShiftAppDto(SHIFT_ID, DOCTOR_ID, "张三", DEPT_ID, "内科", LocalDate.of(2026, 8, 13),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("45.00"), 20, 3, 17, "CLOSED");
        when(shiftAdminService.close(SHIFT_ID)).thenReturn(dto);

        TestIo.input("shiftId", SHIFT_ID);
        ResponseEntity<ShiftInfraResult> response = controller.close(SHIFT_ID);
        TestIo.output("status", response.getBody().getStatus());
        TestIo.output("statusCode", response.getStatusCode().value());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("CLOSED", response.getBody().getStatus());
        verify(shiftAdminService).close(SHIFT_ID);
    }

    @Test
    void open_shouldReturnOpenResult() {
        ShiftAdminAppService shiftAdminService = mock(ShiftAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("operator-1"));
        ShiftAdminInfraController controller = new ShiftAdminInfraController(shiftAdminService, tokenContextProvider);
        ShiftAppDto dto = new ShiftAppDto(SHIFT_ID, DOCTOR_ID, "张三", DEPT_ID, "内科", LocalDate.of(2026, 8, 13),
                SlotPeriodDomainEnum.MORNING, "08:00-12:00", new BigDecimal("45.00"), 20, 3, 17, "OPEN");
        when(shiftAdminService.open(SHIFT_ID)).thenReturn(dto);

        TestIo.input("shiftId", SHIFT_ID);
        ResponseEntity<ShiftInfraResult> response = controller.open(SHIFT_ID);
        TestIo.output("status", response.getBody().getStatus());
        TestIo.output("statusCode", response.getStatusCode().value());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("OPEN", response.getBody().getStatus());
        verify(shiftAdminService).open(SHIFT_ID);
    }
}
