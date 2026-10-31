package com.drizzlepal.domains.schedule.infrastructure.persistence.query;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;
import com.drizzlepal.domains.schedule.infrastructure.AbstractIntegrationTest;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleQueryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ScheduleRepositoryDomainRepository scheduleRepository;

    @Test
    void findPage_shouldFilterByOwnerId() {
        scheduleRepository.save(schedule("sch-1", "user-1", "评审会议", 9, 10));
        scheduleRepository.save(schedule("sch-2", "user-2", "培训", 9, 10));

        var page = scheduleRepository.findPage(1, 10, null, "user-1", null, null, null);

        TestIo.input("ownerId", "user-1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("评审会议", page.getRecords().get(0).getTitle());
    }

    @Test
    void findPage_shouldFilterByTagIds() {
        scheduleRepository.save(schedule("sch-1", "user-1", "评审会议", 9, 10, List.of("tag-1")));
        scheduleRepository.save(schedule("sch-2", "user-1", "培训", 9, 10, List.of("tag-2")));

        var page = scheduleRepository.findPage(1, 10, null, "user-1", null, null, List.of("tag-1"));

        TestIo.input("tagId", "tag-1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("评审会议", page.getRecords().get(0).getTitle());
    }

    @Test
    void findById_shouldReturnSchedule() {
        scheduleRepository.save(schedule("sch-1", "user-1", "评审会议", 9, 10));

        ScheduleDomainAggregate found = scheduleRepository.findById(new ScheduleIdDomainValueObj("sch-1")).get();

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("title", found.getTitle());
        assertEquals("评审会议", found.getTitle());
    }

    private ScheduleDomainAggregate schedule(String id, String ownerId, String title, int startHour, int endHour) {
        return schedule(id, ownerId, title, startHour, endHour, List.of());
    }

    private ScheduleDomainAggregate schedule(String id, String ownerId, String title, int startHour, int endHour,
            List<String> tagIds) {
        return new ScheduleDomainAggregate(new ScheduleIdDomainValueObj(id), ownerId, title, null,
                LocalDateTime.of(2026, 8, 4, startHour, 0), LocalDateTime.of(2026, 8, 4, endHour, 0), false, null,
                SchedulePriorityDomainEnum.MEDIUM, ScheduleStatusDomainEnum.PENDING, tagIds);
    }

}
