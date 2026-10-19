package com.drizzlepal.domains.schedule.infrastructure.persistence.query;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.schedule.application.query.ScheduleQuery;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotFoundException;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.infrastructure.persistence.assembler.ScheduleAssembler;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleDO;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleMapper;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleTagMapper;

@Component
public class ScheduleQueryImpl implements ScheduleQuery {

    private final ScheduleMapper scheduleMapper;

    private final ScheduleTagMapper scheduleTagMapper;

    private final ScheduleAssembler scheduleAssembler;

    /**
     * 构造日程查询实现。
     *
     * @param scheduleMapper
     *        日程 Mapper
     * @param scheduleTagMapper
     *        日程标签关联 Mapper
     * @param scheduleAssembler
     *        日程装配器
     */
    public ScheduleQueryImpl(ScheduleMapper scheduleMapper, ScheduleTagMapper scheduleTagMapper,
            ScheduleAssembler scheduleAssembler) {
        this.scheduleMapper = scheduleMapper;
        this.scheduleTagMapper = scheduleTagMapper;
        this.scheduleAssembler = scheduleAssembler;
    }

    @Override
    public Schedule findById(ScheduleId id) {
        QueryWrapper<ScheduleDO> wrapper = new QueryWrapper<>();
        wrapper.eq("id", id.getValue());
        wrapper.eq("deleted", Boolean.FALSE);
        ScheduleDO dataObject = scheduleMapper.selectOne(wrapper);
        Schedule schedule = dataObject == null
                ? null
                : scheduleAssembler.toDomain(dataObject,
                        scheduleTagMapper.selectTagIdsByScheduleId(dataObject.getId()));
        if (schedule == null) {
            throw new ScheduleNotFoundException(id.getValue());
        }
        return schedule;
    }

    @Override
    public PageResult<Schedule> findPage(int page, int size, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds) {
        Page<ScheduleDO> mpPage = new Page<>(page, size);
        QueryWrapper<ScheduleDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (ownerId != null && !ownerId.isBlank()) {
            wrapper.eq("owner_id", ownerId);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("title", keyword);
        }
        if (endTime != null) {
            wrapper.le("start_time", endTime);
        }
        if (startTime != null) {
            wrapper.ge("end_time", startTime);
        }
        if (tagIds != null && !tagIds.isEmpty()) {
            List<String> scheduleIds = scheduleTagMapper.selectScheduleIdsByTagIds(tagIds);
            if (scheduleIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, page, size);
            }
            wrapper.in("id", scheduleIds);
        }
        wrapper.orderByAsc("start_time");
        mpPage = scheduleMapper.selectPage(mpPage, wrapper);
        List<Schedule> records = mpPage.getRecords().stream().map(dataObject -> scheduleAssembler.toDomain(dataObject,
                scheduleTagMapper.selectTagIdsByScheduleId(dataObject.getId()))).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
