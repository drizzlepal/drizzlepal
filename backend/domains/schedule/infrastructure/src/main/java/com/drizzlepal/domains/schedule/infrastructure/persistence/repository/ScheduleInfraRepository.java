package com.drizzlepal.domains.schedule.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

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
import com.drizzlepal.domains.schedule.infrastructure.assembler.ScheduleInfraAssembler;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleInfraDataObj;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleTagRelationInfraDataObj;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleInfraMapper;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleTagInfraMapper;

@Repository
public class ScheduleInfraRepository extends BaseMybatisPlusRepository<ScheduleInfraMapper, ScheduleInfraDataObj>
        implements ScheduleRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 日程领域对象与数据对象的装配器
     */
    private final ScheduleInfraAssembler scheduleAssembler;

    /**
     * 日程标签关联数据访问映射器
     */
    private final ScheduleTagInfraMapper scheduleTagMapper;

    /**
     * 令牌上下文提供者，用于获取当前操作用户身份
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造日程仓储实现。
     *
     * @param scheduleMapper       日程 Mapper
     * @param scheduleAssembler    日程装配器
     * @param scheduleTagMapper    日程标签关联 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public ScheduleInfraRepository(ScheduleInfraMapper scheduleMapper, ScheduleInfraAssembler scheduleAssembler,
            ScheduleTagInfraMapper scheduleTagMapper, TokenContextProvider tokenContextProvider) {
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
    public List<ScheduleDomainAggregate> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds) {
        QueryWrapper<ScheduleInfraDataObj> wrapper = new QueryWrapper<>();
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
            schedule.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            ScheduleInfraDataObj dataObject = new ScheduleInfraDataObj();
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
            ScheduleTagRelationInfraDataObj relation = new ScheduleTagRelationInfraDataObj();
            relation.setScheduleId(scheduleId);
            relation.setTagId(tagId);
            relation.setCreatedAt(now);
            scheduleTagMapper.insert(relation);
        }
    }

    @Override
    protected void beforeCreate(ScheduleInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ScheduleInfraDataObj existed, ScheduleInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

    @Override
    public PageResult<ScheduleDomainAggregate> findPage(int page, int size, String keyword, String ownerId,
            LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds) {
        Page<ScheduleInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<ScheduleInfraDataObj> wrapper = new QueryWrapper<>();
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
        List<ScheduleDomainAggregate> records = mpPage.getRecords().stream().map(dataObject -> scheduleAssembler
                .toDomain(dataObject, scheduleTagMapper.selectTagIdsByScheduleId(dataObject.getId()))).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
