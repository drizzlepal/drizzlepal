package com.drizzlepal.domains.schedule.infrastructure.persistence.assembler;

import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriority;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatus;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleDO;

@Component
public class ScheduleAssembler implements InfrastructureAssembler {

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        日程数据对象
     * @return 日程领域聚合，入参为空时返回 null
     */
    public Schedule toDomain(ScheduleDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        Schedule schedule = new Schedule(new ScheduleId(dataObject.getId()), dataObject.getOwnerId(),
                dataObject.getTitle(), dataObject.getDescription(), dataObject.getStartTime(), dataObject.getEndTime(),
                Boolean.TRUE.equals(dataObject.getAllDay()), dataObject.getLocation(),
                SchedulePriority.valueOf(dataObject.getPriority()), ScheduleStatus.valueOf(dataObject.getStatus()));
        schedule.setCreatedBy(dataObject.getCreatedBy());
        schedule.setUpdatedBy(dataObject.getUpdatedBy());
        schedule.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        schedule.setDeletedBy(dataObject.getDeletedBy());
        schedule.setCreatedAt(dataObject.getCreatedAt());
        schedule.setUpdatedAt(dataObject.getUpdatedAt());
        schedule.setDeletedAt(dataObject.getDeletedAt());
        return schedule;
    }

    /**
     * 数据对象转领域聚合，并附加标签标识列表。
     *
     * @param dataObject
     *        日程数据对象
     * @param tagIds
     *        标签标识列表
     * @return 日程领域聚合
     */
    public Schedule toDomain(ScheduleDO dataObject, List<String> tagIds) {
        Schedule schedule = toDomain(dataObject);
        if (schedule != null) {
            schedule.setTagIds(tagIds);
        }
        return schedule;
    }

    /**
     * 领域聚合转数据对象。
     *
     * @param schedule
     *        日程领域聚合
     * @return 日程数据对象
     */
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
