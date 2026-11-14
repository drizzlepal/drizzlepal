package com.drizzlepal.domains.schedule.infrastructure.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.infrastructure.controller.ScheduleAdminInfraController;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** ScheduleAdminInfraController delete 补充测试。 */
class ScheduleAdminInfraControllerDeleteTest {

    @Test
    void delete_shouldReturnNoContent() {
        ScheduleAdminAppService adminService = mock(ScheduleAdminAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("op-1"));

        ScheduleAdminInfraController controller =
                new ScheduleAdminInfraController(adminService, tokenContextProvider);

        TestIo.input("id", "sch-1");
        var response = controller.delete("sch-1");
        TestIo.output("statusCode", response.getStatusCode().value());
        assertEquals(204, response.getStatusCode().value());
    }

}
