package com.drizzlepal.domains.schedule.application.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;

import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.port.ScheduleAuthorizationAppPort;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class ScheduleAdminAppServiceImpl implements ScheduleAdminAppService, ApplicationService {

    /**
     * 日程仓储
     */
    private final ScheduleRepositoryDomainRepository scheduleRepository;
    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;
    /**
     * 标签查询端口
     */
    private final TagQueryPortDomainPort tagQueryPort;
    /**
     * 日程授权应用端口
     */
    private final ScheduleAuthorizationAppPort scheduleAuthorizationPort;

    /**
     * 构造日程管理应用服务。
     *
     * @param scheduleRepository         日程仓储
     * @param domainLogger               领域日志端口
     * @param tagQueryPort               标签查询端口
     * @param scheduleAuthorizationPort  日程授权应用端口
     */
    public ScheduleAdminAppServiceImpl(ScheduleRepositoryDomainRepository scheduleRepository, DomainLogger domainLogger,
            TagQueryPortDomainPort tagQueryPort, ScheduleAuthorizationAppPort scheduleAuthorizationPort) {
        this.scheduleRepository = scheduleRepository;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
        this.scheduleAuthorizationPort = scheduleAuthorizationPort;
    }

    @Override
    public ScheduleAppDto findById(String id, String operatorId) {
        scheduleAuthorizationPort.ensureResourceGranted(operatorId, "api.admin.schedules.detail");
        return scheduleRepository.findById(new ScheduleIdDomainValueObj(id)).map(this::toResult).get();
    }

    @Override
    public PageResult<ScheduleAppDto> page(Pageable pageable, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds, String operatorId) {
        scheduleAuthorizationPort.ensureResourceGranted(operatorId, "api.admin.schedules.page");
        PageResult<ScheduleDomainAggregate> result = scheduleRepository.findPage(pageable.getPage(), pageable.getSize(),
                keyword, ownerId, startTime, endTime, tagIds);
        List<ScheduleDomainAggregate> records = result.getRecords();
        Map<String, TagInfoDomainValueObj> tagIndex = loadTagIndex(
                records.stream().flatMap(schedule -> schedule.getTagIds().stream()).toList());
        List<ScheduleAppDto> results = records.stream().map(schedule -> toResult(schedule, tagIndex)).toList();
        return new PageResult<>(results, result.getTotal(), result.getPage(), result.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        scheduleAuthorizationPort.ensureResourceGranted(operatorId, "api.admin.schedules.delete");
        scheduleRepository.deleteById(new ScheduleIdDomainValueObj(id));
        domainLogger.trace(System.currentTimeMillis() - start, "管理员删除日程", Map.of("scheduleId", id));
    }

    private Map<String, TagInfoDomainValueObj> loadTagIndex(List<String> tagIds) {
        if (tagIds.isEmpty()) {
            return Map.of();
        }
        return tagQueryPort.findByIds(tagIds).stream()
                .collect(Collectors.toMap(TagInfoDomainValueObj::getId, Function.identity()));
    }

    private ScheduleAppDto toResult(ScheduleDomainAggregate schedule) {
        return toResult(schedule, loadTagIndex(schedule.getTagIds()));
    }

    private ScheduleAppDto toResult(ScheduleDomainAggregate schedule, Map<String, TagInfoDomainValueObj> tagIndex) {
        List<TagInfoDomainValueObj> tags = schedule.getTagIds().stream().map(tagIndex::get).filter(Objects::nonNull)
                .toList();
        return new ScheduleAppDto(schedule.getId().getValue(), schedule.getOwnerId(), schedule.getTitle(),
                schedule.getDescription(), schedule.getStartTime(), schedule.getEndTime(), schedule.isAllDay(),
                schedule.getLocation(), schedule.getPriority().name(), schedule.getStatus().name(), tags);
    }

}
