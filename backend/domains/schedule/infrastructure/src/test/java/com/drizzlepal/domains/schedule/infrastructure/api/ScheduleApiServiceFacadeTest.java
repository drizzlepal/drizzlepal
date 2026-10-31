package com.drizzlepal.domains.schedule.infrastructure.api;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.api.command.GetScheduleByIdRpcApiCommand;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScheduleApiServiceFacadeTest {

    @Test
    void getScheduleById_shouldDelegateAndMapResult() {
        ScheduleAdminAppService scheduleAdminService = mock(ScheduleAdminAppService.class);
        ScheduleAppService scheduleService = mock(ScheduleAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("op-1"));
        when(scheduleAdminService.findById(anyString(), anyString()))
                .thenReturn(new ScheduleAppDto("sch-1", "user-1", "评审会议", "讨论", LocalDateTime.of(2026, 8, 4, 9, 0),
                        LocalDateTime.of(2026, 8, 4, 10, 0), false, "会议室 A", "HIGH", "PENDING",
                        List.of(new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", null))));
        ScheduleApiServiceFacadeInfraApi facade = new ScheduleApiServiceFacadeInfraApi(scheduleAdminService,
                scheduleService, tokenContextProvider);

        var result = facade.getScheduleById(new GetScheduleByIdRpcApiCommand("sch-1"));

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("title", result.getTitle());
        TestIo.output("tagCount", result.getTags().size());
        assertEquals("sch-1", result.getId());
        assertEquals("评审会议", result.getTitle());
        assertEquals(1, result.getTags().size());
        assertEquals("工作", result.getTags().get(0).getName());
    }

}
