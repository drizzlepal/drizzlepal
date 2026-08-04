package com.drizzlepal.domains.schedule.infrastructure.api;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.api.command.ApiGetScheduleByIdCommand;
import com.drizzlepal.domains.schedule.application.admin.ScheduleAdminService;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScheduleApiServiceFacadeTest {

    @Test
    void getScheduleById_shouldDelegateAndMapResult() {
        ScheduleAdminService scheduleAdminService = mock(ScheduleAdminService.class);
        when(scheduleAdminService.findById(any()))
                .thenReturn(new ScheduleResult("sch-1", "user-1", "评审会议", "讨论", LocalDateTime.of(2026, 8, 4, 9, 0),
                        LocalDateTime.of(2026, 8, 4, 10, 0), false, "会议室 A", "HIGH", "PENDING"));
        ScheduleApiServiceFacade facade = new ScheduleApiServiceFacade(scheduleAdminService);

        var result = facade.getScheduleById(new ApiGetScheduleByIdCommand("sch-1"));

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("title", result.getTitle());
        assertEquals("sch-1", result.getId());
        assertEquals("评审会议", result.getTitle());
    }

}
