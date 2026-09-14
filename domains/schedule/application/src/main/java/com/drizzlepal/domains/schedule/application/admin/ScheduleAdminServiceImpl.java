package com.drizzlepal.domains.schedule.application.admin;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.schedule.application.query.ScheduleQuery;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPort;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.schedule.application.authorization.ScheduleAuthorizationPort;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepository;

public class ScheduleAdminServiceImpl extends AbstractApplicationService implements ScheduleAdminService {

    private final ScheduleRepository scheduleRepository;
    private final ScheduleQuery scheduleQuery;
    private final DomainLogger domainLogger;
    private final TagQueryPort tagQueryPort;
    private final ScheduleAuthorizationPort scheduleAuthorizationPort;

    /**
     * 构造日程管理服务。
     *
     * @param scheduleRepository
     *        日程仓储
     * @param scheduleQuery
     *        日程查询
     * @param domainLogger
     *        领域日志
     * @param tagQueryPort
     *        标签查询端口
     * @param scheduleAuthorizationPort
     *        日程授权端口
     */
    public ScheduleAdminServiceImpl(ScheduleRepository scheduleRepository, ScheduleQuery scheduleQuery,
            DomainLogger domainLogger, TagQueryPort tagQueryPort, ScheduleAuthorizationPort scheduleAuthorizationPort) {
        this.scheduleRepository = scheduleRepository;
        this.scheduleQuery = scheduleQuery;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
        this.scheduleAuthorizationPort = scheduleAuthorizationPort;
    }

    @Override
    public ScheduleResult findById(String id, String operatorId) {
        scheduleAuthorizationPort.ensureResourceGranted(operatorId, "api.admin.schedules.detail");
        return toResult(scheduleQuery.findById(new ScheduleId(id)));
    }

    @Override
    public PageResult<ScheduleResult> page(Pageable pageable, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds, String operatorId) {
        scheduleAuthorizationPort.ensureResourceGranted(operatorId, "api.admin.schedules.page");
        PageResult<Schedule> result = scheduleQuery.findPage(pageable.getPage(), pageable.getSize(), keyword, ownerId,
                startTime, endTime, tagIds);
        List<Schedule> records = result.getRecords();
        Map<String, TagInfo> tagIndex = loadTagIndex(
                records.stream().flatMap(schedule -> schedule.getTagIds().stream()).toList());
        List<ScheduleResult> results = records.stream().map(schedule -> toResult(schedule, tagIndex)).toList();
        return new PageResult<>(results, result.getTotal(), result.getPage(), result.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        scheduleAuthorizationPort.ensureResourceGranted(operatorId, "api.admin.schedules.delete");
        scheduleRepository.deleteById(new ScheduleId(id));
        domainLogger.operation("管理员删除日程 scheduleId={}", id);
    }

    private Map<String, TagInfo> loadTagIndex(List<String> tagIds) {
        if (tagIds.isEmpty()) {
            return Map.of();
        }
        return tagQueryPort.findByIds(tagIds).stream().collect(Collectors.toMap(TagInfo::getId, Function.identity()));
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
