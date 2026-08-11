package com.drizzlepal.domains.schedule.infrastructure.persistence.assembler;

import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriority;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatus;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleDO;

@Component
public class ScheduleAssembler {

    public Schedule toDomain(ScheduleDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        return new Schedule(new ScheduleId(dataObject.getId()), dataObject.getOwnerId(), dataObject.getTitle(),
                dataObject.getDescription(), dataObject.getStartTime(), dataObject.getEndTime(),
                Boolean.TRUE.equals(dataObject.getAllDay()), dataObject.getLocation(),
                SchedulePriority.valueOf(dataObject.getPriority()), ScheduleStatus.valueOf(dataObject.getStatus()));
    }

    public Schedule toDomain(ScheduleDO dataObject, List<String> tagIds) {
        Schedule schedule = toDomain(dataObject);
        if (schedule != null) {
            schedule.setTagIds(tagIds);
        }
        return schedule;
    }

    public ScheduleDO toDataObject(Schedule schedule) {
        ScheduleDO dataObject = new ScheduleDO();
        dataObject.setId(schedule.getId().getValue());
        dataObject.setOwnerId(schedule.getOwnerId());
        dataObject.setTitle(schedule.getTitle());
        dataObject.setDescription(schedule.getDescription());
        dataObject.setStartTime(schedule.getStartTime());
        dataObject.setEndTime(schedule.getEndTime());
        dataObject.setAllDay(schedule.isAllDay());
        dataObject.setLocation(schedule.getLocation());
        dataObject.setPriority(schedule.getPriority().name());
        dataObject.setStatus(schedule.getStatus().name());
        return dataObject;
    }

}
