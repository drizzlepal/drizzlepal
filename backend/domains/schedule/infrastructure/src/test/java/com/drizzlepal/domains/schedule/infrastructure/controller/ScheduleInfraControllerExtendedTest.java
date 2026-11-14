package com.drizzlepal.domains.schedule.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.infrastructure.controller.request.ScheduleUpdateInfraRequest;
import com.drizzlepal.domains.schedule.infrastructure.controller.response.ScheduleInfraResult;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** ScheduleInfraController 补充测试（update/findById/delete/currentUserId 分支）。 */
class ScheduleInfraControllerExtendedTest {

    @Test
    void update_shouldReturnUpdatedResult() {
        ScheduleAppService service = mock(ScheduleAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(service.update(any(), anyString()))
                .thenReturn(new ScheduleAppDto("sch-1", "user-1", "updated", "desc",
                        LocalDateTime.of(2026, 8, 4, 9, 0), LocalDateTime.of(2026, 8, 4, 10, 0),
                        false, "loc", "HIGH", "COMPLETED", List.of()));

        ScheduleInfraController controller = new ScheduleInfraController(service, tokenContextProvider);

        ScheduleUpdateInfraRequest request = new ScheduleUpdateInfraRequest();
        request.setTitle("updated");
        request.setStartTime(LocalDateTime.of(2026, 8, 4, 9, 0));
        request.setEndTime(LocalDateTime.of(2026, 8, 4, 10, 0));

        TestIo.input("id", "sch-1");
        TestIo.input("request", request);
        ResponseEntity<ScheduleInfraResult> response = controller.update("sch-1", request);
        TestIo.output("statusCode", response.getStatusCode().value());
        assertEquals(200, response.getStatusCode().value());
        assertEquals("updated", response.getBody().getTitle());
    }

    @Test
    void findById_shouldReturnDetail() {
        ScheduleAppService service = mock(ScheduleAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(service.findById(anyString(), anyString()))
                .thenReturn(new ScheduleAppDto("sch-1", "user-1", "title", "desc",
                        LocalDateTime.of(2026, 8, 4, 9, 0), LocalDateTime.of(2026, 8, 4, 10, 0),
                        false, "loc", "HIGH", "PENDING", List.of()));

        ScheduleInfraController controller = new ScheduleInfraController(service, tokenContextProvider);

        TestIo.input("id", "sch-1");
        ResponseEntity<ScheduleInfraResult> response = controller.findById("sch-1");
        TestIo.output("statusCode", response.getStatusCode().value());
        assertEquals(200, response.getStatusCode().value());
        assertEquals("title", response.getBody().getTitle());
    }

    @Test
    void delete_shouldReturnNoContent() {
        ScheduleAppService service = mock(ScheduleAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        ScheduleInfraController controller = new ScheduleInfraController(service, tokenContextProvider);

        TestIo.input("id", "sch-1");
        ResponseEntity<Void> response = controller.delete("sch-1");
        TestIo.output("statusCode", response.getStatusCode().value());
        assertEquals(204, response.getStatusCode().value());
    }

    @Test
    void currentUserId_shouldThrowWhenEmpty() {
        ScheduleAppService service = mock(ScheduleAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());

        ScheduleInfraController controller = new ScheduleInfraController(service, tokenContextProvider);

        TestIo.input("method", "currentUserId");
        assertThrows(CurrentUserNotFoundAppException.class, () -> controller.findById("sch-1"));
        TestIo.output("exceptionThrown", true);
    }

    @SuppressWarnings("unchecked")
    private void invokeCurrentUserId(ScheduleInfraController controller) throws Exception {
        java.lang.reflect.Method method =
                ScheduleInfraController.class.getDeclaredMethod("currentUserId");
        method.setAccessible(true);
        method.invoke(controller);
    }

}
