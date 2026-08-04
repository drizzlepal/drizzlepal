package com.drizzlepal.domains.schedule.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepository;
import com.drizzlepal.domains.schedule.infrastructure.persistence.assembler.ScheduleAssembler;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleDO;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleMapper;

@Repository
public class ScheduleRepositoryImpl extends BaseMybatisPlusRepository<ScheduleMapper, ScheduleDO>
        implements
            ScheduleRepository {

    private final ScheduleAssembler scheduleAssembler;

    private final TokenContextProvider tokenContextProvider;

    public ScheduleRepositoryImpl(ScheduleMapper scheduleMapper, ScheduleAssembler scheduleAssembler,
            TokenContextProvider tokenContextProvider) {
        super(scheduleMapper);
        this.scheduleAssembler = scheduleAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public Schedule save(Schedule schedule) {
        saveOrUpdate(scheduleAssembler.toDataObject(schedule));
        return schedule;
    }

    @Override
    public Optional<Schedule> findById(ScheduleId id) {
        return findActiveById(id.getValue()).map(scheduleAssembler::toDomain);
    }

    @Override
    public List<Schedule> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime) {
        QueryWrapper<ScheduleDO> wrapper = new QueryWrapper<>();
        wrapper.eq("owner_id", ownerId);
        wrapper.eq("deleted", Boolean.FALSE);
        if (endTime != null) {
            wrapper.le("start_time", endTime);
        }
        if (startTime != null) {
            wrapper.ge("end_time", startTime);
        }
        wrapper.orderByAsc("start_time");
        return mapper.selectList(wrapper).stream().map(scheduleAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(ScheduleId id) {
        ScheduleDO dataObject = new ScheduleDO();
        dataObject.setId(id.getValue());
        dataObject.setDeletedBy(tokenContextProvider.getUserId().orElse(null));
        dataObject.setDeletedAt(LocalDateTime.now());
        softDeleteById(dataObject);
    }

    @Override
    protected void beforeCreate(ScheduleDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ScheduleDO existed, ScheduleDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
