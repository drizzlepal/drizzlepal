package com.drizzlepal.domains.schedule.infrastructure.controller.admin;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.infrastructure.controller.ScheduleAdminInfraController;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ScheduleAdminInfraController.class)
class ScheduleAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ScheduleAdminAppService scheduleAdminService;

    @MockitoBean
    private ScheduleAppService scheduleService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void page_shouldReturnPagedResult() throws Exception {
        when(scheduleAdminService.page(any(), any(), any(), any(), any(), any(), anyString()))
                .thenReturn(new PageResult<>(List.of(scheduleResult("sch-1", "评审会议")), 1, 1, 20));
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("op-1"));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/schedules").param("ownerId", "user-1").param("tagIds", "tag-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].id").value("sch-1"));
    }

    @Test
    void findById_shouldReturnDetail() throws Exception {
        when(scheduleAdminService.findById(anyString(), anyString())).thenReturn(scheduleResult("sch-1", "评审会议"));
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("op-1"));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/admin/schedules/sch-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("评审会议"));
    }

    private ScheduleAppDto scheduleResult(String id, String title) {
        return new ScheduleAppDto(id, "user-1", title, "讨论", LocalDateTime.of(2026, 8, 4, 9, 0),
                LocalDateTime.of(2026, 8, 4, 10, 0), false, "会议室 A", "HIGH", "PENDING", List.of());
    }

}
