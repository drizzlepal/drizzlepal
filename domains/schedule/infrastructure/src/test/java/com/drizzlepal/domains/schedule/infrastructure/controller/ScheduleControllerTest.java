package com.drizzlepal.domains.schedule.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.application.ScheduleService;
import com.drizzlepal.domains.schedule.application.admin.ScheduleAdminService;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfo;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ScheduleController.class)
class ScheduleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ScheduleService scheduleService;

    @MockitoBean
    private ScheduleAdminService scheduleAdminService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void create_shouldReturn200() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(scheduleService.create(any(), anyString())).thenReturn(
                scheduleResult("sch-1", "评审会议",
                        List.of(new TagInfo("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签"))));
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("title", "评审会议", "description", "讨论", "startTime", "2026-08-04T09:00:00", "endTime",
                        "2026-08-04T10:00:00", "allDay", false, "tagIds", List.of("tag-1")));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/schedules").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("sch-1"))
                .andExpect(jsonPath("$.title").value("评审会议")).andExpect(jsonPath("$.tags[0].name").value("工作"));
    }

    @Test
    void findRange_shouldReturnList() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        when(scheduleService.findRange(anyString(), any(), any(), any()))
                .thenReturn(List.of(scheduleResult("sch-1", "评审会议")));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/schedules").param("startTime", "2026-08-04T08:00:00")
                .param("endTime", "2026-08-04T12:00:00").param("tagIds", "tag-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("sch-1"));
    }

    @Test
    void getTagTree_shouldReturnTagCategoryTree() throws Exception {
        when(scheduleService.getTagTree()).thenReturn(List.of(new TagCategoryNode("cat-1", "类别", null, 1, "desc",
                List.of(), List.of(new TagInfo("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签")))));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/schedules/tags/tree")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("cat-1")).andExpect(jsonPath("$[0].tags[0].name").value("工作"))
                .andExpect(jsonPath("$[0].tags[0].description").value("工作类标签"));
    }

    private ScheduleResult scheduleResult(String id, String title) {
        return scheduleResult(id, title, List.of());
    }

    private ScheduleResult scheduleResult(String id, String title, List<TagInfo> tags) {
        return new ScheduleResult(id, "user-1", title, "讨论", LocalDateTime.of(2026, 8, 4, 9, 0),
                LocalDateTime.of(2026, 8, 4, 10, 0), false, "会议室 A", "HIGH", "PENDING", tags);
    }

}
