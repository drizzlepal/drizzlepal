package com.drizzlepal.domains.schedule.infrastructure.assembler;

import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleInfraDataObj;

@Component
public class ScheduleInfraAssembler implements InfrastructureAssembler {

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        日程数据对象
     * @return 日程领域聚合，入参为空时返回 null
     */
    public ScheduleDomainAggregate toDomain(ScheduleInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj(dataObject.getId()),
                dataObject.getOwnerId(), dataObject.getTitle(), dataObject.getDescription(), dataObject.getStartTime(),
                dataObject.getEndTime(), Boolean.TRUE.equals(dataObject.getAllDay()), dataObject.getLocation(),
                SchedulePriorityDomainEnum.valueOf(dataObject.getPriority()),
                ScheduleStatusDomainEnum.valueOf(dataObject.getStatus()));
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
    public ScheduleDomainAggregate toDomain(ScheduleInfraDataObj dataObject, List<String> tagIds) {
        ScheduleDomainAggregate schedule = toDomain(dataObject);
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
    public ScheduleInfraDataObj toDataObject(ScheduleDomainAggregate schedule) {
        ScheduleInfraDataObj dataObject = new ScheduleInfraDataObj();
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
