package com.drizzlepal.domains.schedule.application.admin;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.schedule.application.query.ScheduleQuery;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepository;

public class ScheduleAdminServiceImpl implements ScheduleAdminService {

    private final ScheduleRepository scheduleRepository;
    private final ScheduleQuery scheduleQuery;
    private final DomainLogger domainLogger;

    public ScheduleAdminServiceImpl(ScheduleRepository scheduleRepository, ScheduleQuery scheduleQuery,
            DomainLogger domainLogger) {
        this.scheduleRepository = scheduleRepository;
        this.scheduleQuery = scheduleQuery;
        this.domainLogger = domainLogger;
    }

    @Override
    public ScheduleResult findById(String id) {
        return toResult(scheduleQuery.findById(new ScheduleId(id)));
    }

    @Override
    public PageResult<ScheduleResult> page(Pageable pageable, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime) {
        PageResult<Schedule> result = scheduleQuery.findPage(pageable.getPage(), pageable.getSize(), keyword, ownerId,
                startTime, endTime);
        return new PageResult<>(result.getRecords().stream().map(this::toResult).toList(), result.getTotal(),
                result.getPage(), result.getSize());
    }

    @Override
    public void delete(String id) {
        scheduleRepository.deleteById(new ScheduleId(id));
        domainLogger.operation("管理员删除日程 scheduleId={}", id);
    }

    private ScheduleResult toResult(Schedule schedule) {
        return new ScheduleResult(schedule.getId().getValue(), schedule.getOwnerId(), schedule.getTitle(),
                schedule.getDescription(), schedule.getStartTime(), schedule.getEndTime(), schedule.isAllDay(),
                schedule.getLocation(), schedule.getPriority().name(), schedule.getStatus().name());
    }

}
