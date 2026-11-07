package com.drizzlepal.domains.schedule.application.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.schedule.application.dto.CreateScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.UpdateScheduleAppDto;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotBelongToUserExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotFoundExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleTagNotFoundExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;

import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class ScheduleAppServiceImpl implements ScheduleAppService, ApplicationService {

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
     * 构造日程应用服务。
     *
     * @param scheduleRepository 日程仓储
     * @param domainLogger       领域日志
     * @param tagQueryPort       标签查询端口
     */
    public ScheduleAppServiceImpl(ScheduleRepositoryDomainRepository scheduleRepository, DomainLogger domainLogger,
            TagQueryPortDomainPort tagQueryPort) {
        this.scheduleRepository = scheduleRepository;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
    }

    @Override
    public ScheduleAppDto create(CreateScheduleAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        List<TagInfoDomainValueObj> tags = resolveRequiredTags(command.getTagIds());
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj(UUID.randomUUID().toString()), ownerId, command.getTitle(),
                command.getDescription(), command.getStartTime(), command.getEndTime(), command.isAllDay(),
                command.getLocation(), command.getPriority(), command.getStatus(), command.getTagIds());
        schedule = scheduleRepository.save(schedule);
        domainLogger.trace(System.currentTimeMillis() - start, "创建日程", Map.of("scheduleId", schedule.getId().getValue(),
                "ownerId", schedule.getOwnerId(), "title", schedule.getTitle()));
        return toResult(schedule, toTagIndex(tags));
    }

    @Override
    public ScheduleAppDto update(UpdateScheduleAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        List<TagInfoDomainValueObj> tags = resolveRequiredTags(command.getTagIds());
        ScheduleDomainAggregate schedule = requireOwnedSchedule(command.getId(), ownerId);
        schedule.setTitle(command.getTitle());
        schedule.setDescription(command.getDescription());
        schedule.setStartTime(command.getStartTime());
        schedule.setEndTime(command.getEndTime());
        schedule.setAllDay(command.isAllDay());
        schedule.setLocation(command.getLocation());
        schedule.setPriority(command.getPriority());
        schedule.setStatus(command.getStatus());
        schedule.setTagIds(command.getTagIds());
        schedule = scheduleRepository.save(schedule);
        domainLogger.trace(System.currentTimeMillis() - start, "更新日程", Map.of("scheduleId", schedule.getId().getValue(),
                "ownerId", schedule.getOwnerId(), "title", schedule.getTitle()));
        return toResult(schedule, toTagIndex(tags));
    }

    @Override
    public ScheduleAppDto findById(String id, String ownerId) {
        return toResult(requireOwnedSchedule(id, ownerId));
    }

    @Override
    public List<ScheduleAppDto> findRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime,
            List<String> tagIds) {
        List<ScheduleDomainAggregate> schedules = scheduleRepository.findByOwnerIdAndTimeRange(ownerId, startTime,
                endTime, tagIds);
        Map<String, TagInfoDomainValueObj> tagIndex = loadTagIndex(
                schedules.stream().flatMap(schedule -> schedule.getTagIds().stream()).toList());
        return schedules.stream().map(schedule -> toResult(schedule, tagIndex)).toList();
    }

    @Override
    public void delete(String id, String ownerId) {
        long start = System.currentTimeMillis();
        ScheduleDomainAggregate schedule = requireOwnedSchedule(id, ownerId);
        scheduleRepository.deleteById(schedule.getId());
        domainLogger.trace(System.currentTimeMillis() - start, "删除日程",
                Map.of("scheduleId", schedule.getId().getValue(), "ownerId", schedule.getOwnerId()));
    }

    @Override
    public List<TagCategoryNodeDomainValueObj> getTagTree() {
        return tagQueryPort.findTagTree();
    }

    private ScheduleDomainAggregate requireOwnedSchedule(String id, String ownerId) {
        ScheduleDomainAggregate schedule = scheduleRepository.findById(new ScheduleIdDomainValueObj(id))
                .orElseThrow(() -> new ScheduleNotFoundExceptionDomainException(id));
        if (!schedule.getOwnerId().equals(ownerId)) {
            throw new ScheduleNotBelongToUserExceptionDomainException(id);
        }
        return schedule;
    }

    private List<TagInfoDomainValueObj> resolveRequiredTags(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        List<TagInfoDomainValueObj> tags = tagQueryPort.findByIds(tagIds);
        Set<String> found = tags.stream().map(TagInfoDomainValueObj::getId).collect(Collectors.toSet());
        tagIds.stream().filter(tagId -> !found.contains(tagId)).findFirst().ifPresent(tagId -> {
            throw new ScheduleTagNotFoundExceptionDomainException(tagId);
        });
        return tags;
    }

    private Map<String, TagInfoDomainValueObj> loadTagIndex(List<String> tagIds) {
        if (tagIds.isEmpty()) {
            return Map.of();
        }
        return toTagIndex(tagQueryPort.findByIds(tagIds));
    }

    private Map<String, TagInfoDomainValueObj> toTagIndex(List<TagInfoDomainValueObj> tags) {
        return tags.stream().collect(Collectors.toMap(TagInfoDomainValueObj::getId, Function.identity()));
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
