package com.drizzlepal.domains.schedule.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;
import com.drizzlepal.domains.schedule.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleInfraDataObj;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleInfraMapper;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ScheduleRepositoryDomainRepository scheduleRepository;

    @Autowired
    private ScheduleInfraMapper scheduleMapper;

    @Test
    void saveAndFindById_shouldReturnSavedSchedule() {
        scheduleRepository.save(schedule("sch-1", "user-1", "评审会议", 9, 10));

        Optional<ScheduleDomainAggregate> found = scheduleRepository.findById(new ScheduleIdDomainValueObj("sch-1"));

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("评审会议", found.get().getTitle());
    }

    @Test
    void save_shouldPersistOperatorAuditFields() {
        scheduleRepository.save(schedule("sch-audit", "user-1", "审计日程", 9, 10));

        ScheduleInfraDataObj dataObject = scheduleMapper.selectById("sch-audit");

        TestIo.input("operatorId", "operator-1");
        TestIo.output("createdBy", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getUpdatedBy());
    }

    @Test
    void findByOwnerIdAndTimeRange_shouldFilterRange() {
        scheduleRepository.save(schedule("sch-1", "user-1", "早会", 9, 10));
        scheduleRepository.save(schedule("sch-2", "user-1", "午会", 13, 14));
        scheduleRepository.save(schedule("sch-3", "user-2", "别人的会", 9, 10));

        List<ScheduleDomainAggregate> found = scheduleRepository.findByOwnerIdAndTimeRange("user-1",
                LocalDateTime.of(2026, 8, 4, 8, 0), LocalDateTime.of(2026, 8, 4, 11, 0), null);

        TestIo.input("ownerId", "user-1");
        TestIo.output("count", found.size());
        assertEquals(1, found.size());
        assertEquals("早会", found.get(0).getTitle());
    }

    @Test
    void findByOwnerIdAndTimeRange_shouldFilterByTagIds() {
        scheduleRepository.save(schedule("sch-1", "user-1", "早会", 9, 10, List.of("tag-1")));
        scheduleRepository.save(schedule("sch-2", "user-1", "午会", 13, 14, List.of("tag-2")));

        List<ScheduleDomainAggregate> found = scheduleRepository.findByOwnerIdAndTimeRange("user-1", null, null,
                List.of("tag-1"));

        TestIo.input("tagId", "tag-1");
        TestIo.output("count", found.size());
        assertEquals(1, found.size());
        assertEquals("早会", found.get(0).getTitle());
    }

    @Test
    void saveWithTags_shouldPersistAndReadTagRelations() {
        scheduleRepository.save(schedule("sch-tag", "user-1", "带标签的日程", 9, 10, List.of("tag-1", "tag-2")));

        Optional<ScheduleDomainAggregate> found = scheduleRepository.findById(new ScheduleIdDomainValueObj("sch-tag"));

        TestIo.input("scheduleId", "sch-tag");
        TestIo.output("tagCount", found.map(schedule -> schedule.getTagIds().size()).orElseGet(() -> 0));
        assertTrue(found.isPresent());
        assertEquals(List.of("tag-1", "tag-2"), found.get().getTagIds());
    }

    @Test
    void deleteById_shouldSoftDeleteViaAggregate() {
        scheduleRepository.save(schedule("sch-del", "user-1", "待删日程", 9, 10));

        scheduleRepository.deleteById(new ScheduleIdDomainValueObj("sch-del"));

        TestIo.input("scheduleId", "sch-del");
        TestIo.output("foundAfterDelete",
                scheduleRepository.findById(new ScheduleIdDomainValueObj("sch-del")).isPresent());
        ScheduleInfraDataObj dataObject = scheduleMapper.selectById("sch-del");
        TestIo.output("deleted", dataObject.getDeleted());
        TestIo.output("deletedBy", dataObject.getDeletedBy());
        assertTrue(scheduleRepository.findById(new ScheduleIdDomainValueObj("sch-del")).isEmpty());
        assertTrue(Boolean.TRUE.equals(dataObject.getDeleted()));
        assertEquals("operator-1", dataObject.getDeletedBy());
        assertNotNull(dataObject.getDeletedAt());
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
