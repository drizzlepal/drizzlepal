package com.drizzlepal.domains.schedule.infrastructure.assembler;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleInfraDataObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** ScheduleInfraAssembler 单元测试。 */
class ScheduleInfraAssemblerTest {

    @Test
    void toDomain_shouldReturnNullWhenDataObjectIsNull() {
        ScheduleInfraAssembler assembler = new ScheduleInfraAssembler();

        TestIo.input("dataObject", null);
        ScheduleDomainAggregate result = assembler.toDomain(null);
        TestIo.output("result", result);
        assertNull(result);
    }

    @Test
    void toDomain_shouldMapDataObjectToAggregate() {
        ScheduleInfraAssembler assembler = new ScheduleInfraAssembler();
        ScheduleInfraDataObj dataObject = new ScheduleInfraDataObj();
        dataObject.setId("sch-1");
        dataObject.setOwnerId("user-1");
        dataObject.setTitle("会议");
        dataObject.setDescription("讨论");
        dataObject.setStartTime(LocalDateTime.of(2026, 8, 4, 9, 0));
        dataObject.setEndTime(LocalDateTime.of(2026, 8, 4, 10, 0));
        dataObject.setAllDay(false);
        dataObject.setLocation("会议室A");
        dataObject.setPriority(SchedulePriorityDomainEnum.HIGH.name());
        dataObject.setStatus(ScheduleStatusDomainEnum.COMPLETED.name());
        dataObject.setDeleted(false);
        dataObject.setDeletedBy("op-1");
        dataObject.setCreatedAt(LocalDateTime.of(2026, 8, 4, 8, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 8, 4, 8, 30));

        TestIo.input("id", "sch-1");
        ScheduleDomainAggregate result = assembler.toDomain(dataObject);
        TestIo.output("title", result.getTitle());
        assertEquals("sch-1", result.getId().getValue());
        assertEquals("user-1", result.getOwnerId());
        assertEquals("会议", result.getTitle());
        assertEquals(SchedulePriorityDomainEnum.HIGH, result.getPriority());
        assertEquals(ScheduleStatusDomainEnum.COMPLETED, result.getStatus());
        assertEquals("op-1", result.getDeletedBy());
    }

    @Test
    void toDomainWithTagIds_shouldReturnNullWhenDataObjectIsNull() {
        ScheduleInfraAssembler assembler = new ScheduleInfraAssembler();

        TestIo.input("dataObject", null);
        ScheduleDomainAggregate result = assembler.toDomain(null, List.of("tag-1"));
        TestIo.output("result", result);
        assertNull(result);
    }

    @Test
    void toDataObject_shouldMapAggregateToDataObject() {
        ScheduleInfraAssembler assembler = new ScheduleInfraAssembler();
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj("sch-1"), "user-1", "会议", "描述",
                LocalDateTime.of(2026, 8, 4, 9, 0), LocalDateTime.of(2026, 8, 4, 10, 0),
                true, "地点", SchedulePriorityDomainEnum.LOW, ScheduleStatusDomainEnum.PENDING);

        TestIo.input("scheduleId", "sch-1");
        ScheduleInfraDataObj result = assembler.toDataObject(schedule);
        TestIo.output("priority", result.getPriority());
        assertEquals("sch-1", result.getId());
        assertEquals("LOW", result.getPriority());
        assertEquals("PENDING", result.getStatus());
        assertEquals(Boolean.TRUE, result.getAllDay());
    }

}
