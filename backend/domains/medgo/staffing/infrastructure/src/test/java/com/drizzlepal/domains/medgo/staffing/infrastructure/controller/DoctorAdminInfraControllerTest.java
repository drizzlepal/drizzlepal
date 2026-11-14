package com.drizzlepal.domains.medgo.staffing.infrastructure.controller;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminAppService;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request.DoctorCreateInfraRequest;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request.DoctorUpdateInfraRequest;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DoctorInfraResult;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.PageInfraResult;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DoctorAdminInfraControllerTest {

    @Test
    void shouldPage() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        DoctorAppDto dto = new DoctorAppDto("doctor-1", "dept-1", "心内科", "张三",
                DoctorTitleDomainEnum.CHIEF, "主任医师", List.of("心内科"), "intro",
                "avatar.jpg", new java.math.BigDecimal("4.5"), 10, true, "studio-1");
        when(service.listDoctors(null, null, null, 1, 20))
                .thenReturn(new PageResult<>(List.of(dto), 1, 1, 20));
        DoctorAdminInfraController controller = new DoctorAdminInfraController(service, mock(TokenContextProvider.class));
        TestIo.input("page", 1);
        ResponseEntity<PageInfraResult<DoctorInfraResult>> response = controller.page(null, null, null, 1, 20);
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().getTotal());
        assertEquals("张三", response.getBody().getRecords().get(0).getName());
    }

    @Test
    void shouldCreate() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        DoctorAppDto dto = new DoctorAppDto("doctor-1", "dept-1", "心内科", "张三",
                DoctorTitleDomainEnum.CHIEF, "主任医师", List.of("心内科"), "intro",
                "avatar.jpg", new java.math.BigDecimal("4.5"), 10, true, "studio-1");
        when(service.createDoctor(any())).thenReturn(dto);
        DoctorAdminInfraController controller = new DoctorAdminInfraController(service, mock(TokenContextProvider.class));
        DoctorCreateInfraRequest request = new DoctorCreateInfraRequest();
        request.setDeptId("dept-1");
        request.setName("张三");
        request.setTitle(DoctorTitleDomainEnum.CHIEF);
        request.setSkills(List.of("心内科"));
        request.setIntro("intro");
        request.setAvatar("avatar.jpg");
        request.setAccepting(true);
        request.setStudioId("studio-1");
        TestIo.input("name", "张三");
        ResponseEntity<DoctorInfraResult> response = controller.create(request);
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("张三", response.getBody().getName());
    }

    @Test
    void shouldUpdateWhenOperatorPresent() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        DoctorAppDto dto = new DoctorAppDto("doctor-1", "dept-1", "心内科", "张三",
                DoctorTitleDomainEnum.CHIEF, "主任医师", List.of("心内科"), "intro",
                "avatar.jpg", java.math.BigDecimal.ZERO, 0, true, null);
        when(service.updateDoctor(any())).thenReturn(dto);
        DoctorAdminInfraController controller = new DoctorAdminInfraController(service, tokenContextProvider);
        DoctorUpdateInfraRequest request = new DoctorUpdateInfraRequest();
        request.setDeptId("dept-1");
        request.setName("张三");
        request.setTitle(DoctorTitleDomainEnum.CHIEF);
        request.setSkills(List.of("心内科"));
        request.setIntro("intro");
        request.setAvatar("avatar.jpg");
        request.setAccepting(true);
        request.setStudioId("studio-1");
        TestIo.input("id", "doctor-1");
        TestIo.input("operator", "user-1");
        ResponseEntity<DoctorInfraResult> response = controller.update("doctor-1", request);
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void shouldRejectUpdateWhenOperatorAbsent() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        DoctorAdminInfraController controller = new DoctorAdminInfraController(service, tokenContextProvider);
        DoctorUpdateInfraRequest request = new DoctorUpdateInfraRequest();
        TestIo.input("operator", null);
        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> controller.update("doctor-1", request));
        TestIo.output("message", ex.getMessage());
        assertNotNull(ex.getMessage());
    }

    @Test
    void shouldSetAcceptingWhenOperatorPresent() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        DoctorAppDto dto = new DoctorAppDto("doctor-1", "dept-1", "心内科", "张三",
                DoctorTitleDomainEnum.CHIEF, "主任医师", List.of("心内科"), "intro",
                "avatar.jpg", java.math.BigDecimal.ZERO, 0, false, null);
        when(service.setDoctorAccepting("doctor-1", false)).thenReturn(dto);
        DoctorAdminInfraController controller = new DoctorAdminInfraController(service, tokenContextProvider);
        TestIo.input("id", "doctor-1");
        TestIo.input("accepting", false);
        ResponseEntity<DoctorInfraResult> response = controller.setAccepting("doctor-1", false);
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(response.getBody().isAccepting());
    }

    @Test
    void shouldRejectSetAcceptingWhenOperatorAbsent() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        DoctorAdminInfraController controller = new DoctorAdminInfraController(service, tokenContextProvider);
        TestIo.input("operator", null);
        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> controller.setAccepting("doctor-1", true));
        TestIo.output("message", ex.getMessage());
        assertNotNull(ex.getMessage());
    }

    @Test
    void shouldDeleteWhenOperatorPresent() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        doNothing().when(service).deleteDoctor(anyString());
        DoctorAdminInfraController controller = new DoctorAdminInfraController(service, tokenContextProvider);
        TestIo.input("id", "doctor-1");
        TestIo.input("operator", "user-1");
        ResponseEntity<Void> response = controller.delete("doctor-1");
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    }

    @Test
    void shouldRejectDeleteWhenOperatorAbsent() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        DoctorAdminInfraController controller = new DoctorAdminInfraController(service, tokenContextProvider);
        TestIo.input("operator", null);
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> controller.delete("doctor-1"));
        TestIo.output("message", ex.getMessage());
        assertNotNull(ex.getMessage());
    }

}
