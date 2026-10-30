package com.drizzlepal.domains.schedule.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;
import com.drizzlepal.domains.schedule.infrastructure.assembler.ScheduleAssembler;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleDO;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleTagRelationDO;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleMapper;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleTagMapper;

@Repository
public class ScheduleRepositoryImpl extends BaseMybatisPlusRepository<ScheduleMapper, ScheduleDO>
        implements ScheduleRepositoryDomainRepository {

    private final ScheduleAssembler scheduleAssembler;

    private final ScheduleTagMapper scheduleTagMapper;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造日程仓储实现。
     *
     * @param scheduleMapper       日程 Mapper
     * @param scheduleAssembler    日程装配器
     * @param scheduleTagMapper    日程标签关联 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public ScheduleRepositoryImpl(ScheduleMapper scheduleMapper, ScheduleAssembler scheduleAssembler,
            ScheduleTagMapper scheduleTagMapper, TokenContextProvider tokenContextProvider) {
        super(scheduleMapper);
        this.scheduleAssembler = scheduleAssembler;
        this.scheduleTagMapper = scheduleTagMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ScheduleDomainAggregate save(ScheduleDomainAggregate schedule) {
        saveOrUpdate(scheduleAssembler.toDataObject(schedule));
        replaceTags(schedule.getId().getValue(), schedule.getTagIds());
        return schedule;
    }

    @Override
    public Optional<ScheduleDomainAggregate> findById(ScheduleIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(dataObject -> scheduleAssembler.toDomain(dataObject,
                scheduleTagMapper.selectTagIdsByScheduleId(dataObject.getId())));
    }

    @Override
    public List<ScheduleDomainAggregate> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime,
            List<String> tagIds) {
        QueryWrapper<ScheduleDO> wrapper = new QueryWrapper<>();
        wrapper.eq("owner_id", ownerId);
        wrapper.eq("deleted", Boolean.FALSE);
        if (endTime != null) {
            wrapper.le("start_time", endTime);
        }
        if (startTime != null) {
            wrapper.ge("end_time", startTime);
        }
        if (tagIds != null && !tagIds.isEmpty()) {
            List<String> scheduleIds = scheduleTagMapper.selectScheduleIdsByTagIds(tagIds);
            if (scheduleIds.isEmpty()) {
                return List.of();
            }
            wrapper.in("id", scheduleIds);
        }
        wrapper.orderByAsc("start_time");
        return mapper.selectList(wrapper).stream().map(dataObject -> scheduleAssembler.toDomain(dataObject,
                scheduleTagMapper.selectTagIdsByScheduleId(dataObject.getId()))).toList();
    }

    @Override
    public void deleteById(ScheduleIdDomainValueObj id) {
        findById(id).ifPresent(schedule -> {
            schedule.markDeleted(tokenContextProvider.getUserId().orElse(null));
            ScheduleDO dataObject = new ScheduleDO();
            dataObject.setId(schedule.getId().getValue());
            dataObject.setDeletedBy(schedule.getDeletedBy());
            dataObject.setDeletedAt(schedule.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    private void replaceTags(String scheduleId, List<String> tagIds) {
        scheduleTagMapper.deleteByScheduleId(scheduleId);
        LocalDateTime now = LocalDateTime.now();
        for (String tagId : tagIds) {
            ScheduleTagRelationDO relation = new ScheduleTagRelationDO();
            relation.setScheduleId(scheduleId);
            relation.setTagId(tagId);
            relation.setCreatedAt(now);
            scheduleTagMapper.insert(relation);
        }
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

    @Override
    public PageResult<ScheduleDomainAggregate> findPage(int page, int size, String keyword, String ownerId, LocalDateTime startTime,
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
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<ScheduleDomainAggregate> records = mpPage.getRecords().stream().map(dataObject -> scheduleAssembler.toDomain(dataObject,
                scheduleTagMapper.selectTagIdsByScheduleId(dataObject.getId()))).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
