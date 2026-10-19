package com.drizzlepal.domains.schedule.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.schedule.application.command.CreateScheduleCommand;
import com.drizzlepal.domains.schedule.application.command.UpdateScheduleCommand;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotBelongToUserException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotFoundException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleTagNotFoundException;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPort;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepository;

public class ScheduleServiceImpl extends AbstractApplicationService implements ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final DomainLogger domainLogger;
    private final TagQueryPort tagQueryPort;

    /**
     * 构造日程应用服务。
     *
     * @param scheduleRepository
     *        日程仓储
     * @param domainLogger
     *        领域日志
     * @param tagQueryPort
     *        标签查询端口
     */
    public ScheduleServiceImpl(ScheduleRepository scheduleRepository, DomainLogger domainLogger,
            TagQueryPort tagQueryPort) {
        this.scheduleRepository = scheduleRepository;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
    }

    @Override
    public ScheduleResult create(CreateScheduleCommand command, String ownerId) {
        List<TagInfo> tags = resolveRequiredTags(command.getTagIds());
        Schedule schedule = new Schedule(new ScheduleId(UUID.randomUUID().toString()), ownerId, command.getTitle(),
                command.getDescription(), command.getStartTime(), command.getEndTime(), command.isAllDay(),
                command.getLocation(), command.getPriority(), command.getStatus(), command.getTagIds());
        schedule = scheduleRepository.save(schedule);
        domainLogger.operation("创建日程 scheduleId={} ownerId={} title={}", schedule.getId().getValue(),
                schedule.getOwnerId(), schedule.getTitle());
        return toResult(schedule, toTagIndex(tags));
    }

    @Override
    public ScheduleResult update(UpdateScheduleCommand command, String ownerId) {
        List<TagInfo> tags = resolveRequiredTags(command.getTagIds());
        Schedule schedule = requireOwnedSchedule(command.getId(), ownerId);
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
        domainLogger.operation("更新日程 scheduleId={} ownerId={} title={}", schedule.getId().getValue(),
                schedule.getOwnerId(), schedule.getTitle());
        return toResult(schedule, toTagIndex(tags));
    }

    @Override
    public ScheduleResult findById(String id, String ownerId) {
        return toResult(requireOwnedSchedule(id, ownerId));
    }

    @Override
    public List<ScheduleResult> findRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime,
            List<String> tagIds) {
        List<Schedule> schedules = scheduleRepository.findByOwnerIdAndTimeRange(ownerId, startTime, endTime, tagIds);
        Map<String, TagInfo> tagIndex = loadTagIndex(
                schedules.stream().flatMap(schedule -> schedule.getTagIds().stream()).toList());
        return schedules.stream().map(schedule -> toResult(schedule, tagIndex)).toList();
    }

    @Override
    public void delete(String id, String ownerId) {
        Schedule schedule = requireOwnedSchedule(id, ownerId);
        scheduleRepository.deleteById(schedule.getId());
        domainLogger.operation("删除日程 scheduleId={} ownerId={}", schedule.getId().getValue(), schedule.getOwnerId());
    }

    @Override
    public List<TagCategoryNode> getTagTree() {
        return tagQueryPort.findTagTree();
    }

    private Schedule requireOwnedSchedule(String id, String ownerId) {
        Schedule schedule = scheduleRepository.findById(new ScheduleId(id))
                .orElseThrow(() -> new ScheduleNotFoundException(id));
        if (!schedule.getOwnerId().equals(ownerId)) {
            throw new ScheduleNotBelongToUserException(id);
        }
        return schedule;
    }

    private List<TagInfo> resolveRequiredTags(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        List<TagInfo> tags = tagQueryPort.findByIds(tagIds);
        Set<String> found = tags.stream().map(TagInfo::getId).collect(Collectors.toSet());
        tagIds.stream().filter(tagId -> !found.contains(tagId)).findFirst().ifPresent(tagId -> {
            throw new ScheduleTagNotFoundException(tagId);
        });
        return tags;
    }

    private Map<String, TagInfo> loadTagIndex(List<String> tagIds) {
        if (tagIds.isEmpty()) {
            return Map.of();
        }
        return toTagIndex(tagQueryPort.findByIds(tagIds));
    }

    private Map<String, TagInfo> toTagIndex(List<TagInfo> tags) {
        return tags.stream().collect(Collectors.toMap(TagInfo::getId, Function.identity()));
    }

    private ScheduleResult toResult(Schedule schedule) {
        return toResult(schedule, loadTagIndex(schedule.getTagIds()));
    }

    private ScheduleResult toResult(Schedule schedule, Map<String, TagInfo> tagIndex) {
        List<TagInfo> tags = schedule.getTagIds().stream().map(tagIndex::get).filter(Objects::nonNull).toList();
        return new ScheduleResult(schedule.getId().getValue(), schedule.getOwnerId(), schedule.getTitle(),
                schedule.getDescription(), schedule.getStartTime(), schedule.getEndTime(), schedule.isAllDay(),
                schedule.getLocation(), schedule.getPriority().name(), schedule.getStatus().name(), tags);
    }

}
