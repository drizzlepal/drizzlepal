package com.drizzlepal.domains.medgo.staffing.infrastructure.controller;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingAdminAppService;

import java.util.List;
import java.util.Optional;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request.DepartmentCreateInfraRequest;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request.DepartmentUpdateInfraRequest;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DepartmentInfraResult;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.PageInfraResult;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DepartmentAdminInfraControllerTest {

    @Test
    void shouldPageWhenOperatorPresent() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        DepartmentAppDto dto = new DepartmentAppDto("dept-1", "心内科", "心内", "心血管内科", 1);
        when(service.listDepartments(1, 20)).thenReturn(new PageResult<>(List.of(dto), 1, 1, 20));
        DepartmentAdminInfraController controller =
                new DepartmentAdminInfraController(service, tokenContextProvider);
        TestIo.input("page", 1);
        TestIo.input("operator", "user-1");
        ResponseEntity<PageInfraResult<DepartmentInfraResult>> response = controller.page(1, 20);
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().getTotal());
        assertEquals("心内科", response.getBody().getRecords().get(0).getName());
    }

    @Test
    void shouldRejectPageWhenOperatorAbsent() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        DepartmentAdminInfraController controller =
                new DepartmentAdminInfraController(service, tokenContextProvider);
        TestIo.input("operator", null);
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> controller.page(1, 20));
        TestIo.output("message", ex.getMessage());
        assertNotNull(ex.getMessage());
    }

    @Test
    void shouldCreate() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        DepartmentAppDto dto = new DepartmentAppDto("dept-1", "心内科", "心内", "心血管内科", 1);
        when(service.createDepartment(any())).thenReturn(dto);
        DepartmentAdminInfraController controller =
                new DepartmentAdminInfraController(service, tokenContextProvider);
        DepartmentCreateInfraRequest request = new DepartmentCreateInfraRequest();
        request.setName("心内科");
        request.setAlias("心内");
        request.setDescription("心血管内科");
        request.setSort(1);
        TestIo.input("name", "心内科");
        TestIo.input("operator", "user-1");
        ResponseEntity<DepartmentInfraResult> response = controller.create(request);
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("心内科", response.getBody().getName());
    }

    @Test
    void shouldUpdate() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        DepartmentAppDto dto = new DepartmentAppDto("dept-1", "心内科", "心内", "心血管内科", 1);
        when(service.updateDepartment(any())).thenReturn(dto);
        DepartmentAdminInfraController controller =
                new DepartmentAdminInfraController(service, tokenContextProvider);
        DepartmentUpdateInfraRequest request = new DepartmentUpdateInfraRequest();
        request.setName("心内科");
        request.setAlias("心内");
        request.setDescription("心血管内科");
        request.setSort(1);
        TestIo.input("id", "dept-1");
        TestIo.input("operator", "user-1");
        ResponseEntity<DepartmentInfraResult> response = controller.update("dept-1", request);
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void shouldDelete() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        doNothing().when(service).deleteDepartment(anyString());
        DepartmentAdminInfraController controller =
                new DepartmentAdminInfraController(service, tokenContextProvider);
        TestIo.input("id", "dept-1");
        TestIo.input("operator", "user-1");
        ResponseEntity<Void> response = controller.delete("dept-1");
        TestIo.output("status", response.getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    }

    @Test
    void shouldRejectDeleteWhenOperatorAbsent() {
        StaffingAdminAppService service = mock(StaffingAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        DepartmentAdminInfraController controller =
                new DepartmentAdminInfraController(service, tokenContextProvider);
        TestIo.input("operator", null);
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> controller.delete("dept-1"));
        TestIo.output("message", ex.getMessage());
        assertNotNull(ex.getMessage());
    }

}
