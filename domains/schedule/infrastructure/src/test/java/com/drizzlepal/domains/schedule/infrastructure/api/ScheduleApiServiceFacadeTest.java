package com.drizzlepal.domains.schedule.infrastructure.api;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.api.command.ApiGetScheduleByIdCommand;
import com.drizzlepal.domains.schedule.application.ScheduleService;
import com.drizzlepal.domains.schedule.application.admin.ScheduleAdminService;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScheduleApiServiceFacadeTest {

    @Test
    void getScheduleById_shouldDelegateAndMapResult() {
        ScheduleAdminService scheduleAdminService = mock(ScheduleAdminService.class);
        ScheduleService scheduleService = mock(ScheduleService.class);
        when(scheduleAdminService.findById(any())).thenReturn(new ScheduleResult("sch-1", "user-1", "评审会议", "讨论",
                LocalDateTime.of(2026, 8, 4, 9, 0), LocalDateTime.of(2026, 8, 4, 10, 0), false, "会议室 A", "HIGH",
                "PENDING", List.of(new TagInfo("tag-1", "工作", "cat-1", "#ff0000", null))));
        ScheduleApiServiceFacade facade = new ScheduleApiServiceFacade(scheduleAdminService, scheduleService);

        var result = facade.getScheduleById(new ApiGetScheduleByIdCommand("sch-1"));

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("title", result.getTitle());
        TestIo.output("tagCount", result.getTags().size());
        assertEquals("sch-1", result.getId());
        assertEquals("评审会议", result.getTitle());
        assertEquals(1, result.getTags().size());
        assertEquals("工作", result.getTags().get(0).getName());
    }

}
