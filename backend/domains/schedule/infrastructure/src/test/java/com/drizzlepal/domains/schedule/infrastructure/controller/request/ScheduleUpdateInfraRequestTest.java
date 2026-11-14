package com.drizzlepal.domains.schedule.infrastructure.controller.request;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ScheduleUpdateInfraRequest 单元测试。 */
class ScheduleUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldWork() {
        ScheduleUpdateInfraRequest request = new ScheduleUpdateInfraRequest();
        LocalDateTime startTime = LocalDateTime.of(2026, 8, 4, 9, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 8, 4, 10, 0);

        TestIo.input("title", "会议");
        request.setTitle("会议");
        TestIo.output("title", request.getTitle());
        assertEquals("会议", request.getTitle());

        TestIo.input("description", "讨论");
        request.setDescription("讨论");
        TestIo.output("description", request.getDescription());
        assertEquals("讨论", request.getDescription());

        TestIo.input("startTime", startTime);
        request.setStartTime(startTime);
        TestIo.output("startTime", request.getStartTime());
        assertEquals(startTime, request.getStartTime());

        TestIo.input("endTime", endTime);
        request.setEndTime(endTime);
        TestIo.output("endTime", request.getEndTime());
        assertEquals(endTime, request.getEndTime());

        TestIo.input("allDay", true);
        request.setAllDay(true);
        TestIo.output("allDay", request.isAllDay());
        assertTrue(request.isAllDay());

        TestIo.input("location", "会议室A");
        request.setLocation("会议室A");
        TestIo.output("location", request.getLocation());
        assertEquals("会议室A", request.getLocation());

        TestIo.input("priority", SchedulePriorityDomainEnum.HIGH);
        request.setPriority(SchedulePriorityDomainEnum.HIGH);
        TestIo.output("priority", request.getPriority());
        assertEquals(SchedulePriorityDomainEnum.HIGH, request.getPriority());

        TestIo.input("status", ScheduleStatusDomainEnum.COMPLETED);
        request.setStatus(ScheduleStatusDomainEnum.COMPLETED);
        TestIo.output("status", request.getStatus());
        assertEquals(ScheduleStatusDomainEnum.COMPLETED, request.getStatus());

        TestIo.input("tagIds", List.of("tag-1"));
        request.setTagIds(List.of("tag-1"));
        TestIo.output("tagIds", request.getTagIds());
        assertEquals(List.of("tag-1"), request.getTagIds());
    }

    @Test
    void defaultValues_shouldBeDefaults() {
        ScheduleUpdateInfraRequest request = new ScheduleUpdateInfraRequest();

        TestIo.input("method", "defaultValues");
        TestIo.output("allDay", request.isAllDay());
        assertFalse(request.isAllDay());
    }

}
