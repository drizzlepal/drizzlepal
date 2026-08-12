package com.drizzlepal.domains.schedule.infrastructure.persistence.query;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.application.query.ScheduleQuery;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriority;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatus;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepository;
import com.drizzlepal.domains.schedule.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleQueryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ScheduleQuery scheduleQuery;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Test
    void findPage_shouldFilterByOwnerId() {
        scheduleRepository.save(schedule("sch-1", "user-1", "评审会议", 9, 10));
        scheduleRepository.save(schedule("sch-2", "user-2", "培训", 9, 10));

        var page = scheduleQuery.findPage(1, 10, null, "user-1", null, null, null);

        TestIo.input("ownerId", "user-1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("评审会议", page.getRecords().get(0).getTitle());
    }

    @Test
    void findPage_shouldFilterByTagIds() {
        scheduleRepository.save(schedule("sch-1", "user-1", "评审会议", 9, 10, List.of("tag-1")));
        scheduleRepository.save(schedule("sch-2", "user-1", "培训", 9, 10, List.of("tag-2")));

        var page = scheduleQuery.findPage(1, 10, null, "user-1", null, null, List.of("tag-1"));

        TestIo.input("tagId", "tag-1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("评审会议", page.getRecords().get(0).getTitle());
    }

    @Test
    void findById_shouldReturnSchedule() {
        scheduleRepository.save(schedule("sch-1", "user-1", "评审会议", 9, 10));

        Schedule found = scheduleQuery.findById(new ScheduleId("sch-1"));

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("title", found.getTitle());
        assertEquals("评审会议", found.getTitle());
    }

    private Schedule schedule(String id, String ownerId, String title, int startHour, int endHour) {
        return schedule(id, ownerId, title, startHour, endHour, List.of());
    }

    private Schedule schedule(String id, String ownerId, String title, int startHour, int endHour,
            List<String> tagIds) {
        return new Schedule(new ScheduleId(id), ownerId, title, null, LocalDateTime.of(2026, 8, 4, startHour, 0),
                LocalDateTime.of(2026, 8, 4, endHour, 0), false, null, SchedulePriority.MEDIUM, ScheduleStatus.PENDING,
                tagIds);
    }

}
