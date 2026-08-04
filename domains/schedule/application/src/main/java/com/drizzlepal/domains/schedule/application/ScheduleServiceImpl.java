package com.drizzlepal.domains.schedule.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.schedule.application.command.CreateScheduleCommand;
import com.drizzlepal.domains.schedule.application.command.UpdateScheduleCommand;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotBelongToUserException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotFoundException;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepository;

public class ScheduleServiceImpl implements ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final DomainLogger domainLogger;

    public ScheduleServiceImpl(ScheduleRepository scheduleRepository, DomainLogger domainLogger) {
        this.scheduleRepository = scheduleRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public ScheduleResult create(CreateScheduleCommand command, String ownerId) {
        Schedule schedule = new Schedule(new ScheduleId(UUID.randomUUID().toString()), ownerId, command.getTitle(),
                command.getDescription(), command.getStartTime(), command.getEndTime(), command.isAllDay(),
                command.getLocation(), command.getPriority(), command.getStatus());
        schedule = scheduleRepository.save(schedule);
        domainLogger.operation("创建日程 scheduleId={} ownerId={} title={}", schedule.getId().getValue(),
                schedule.getOwnerId(), schedule.getTitle());
        return toResult(schedule);
    }

    @Override
    public ScheduleResult update(UpdateScheduleCommand command, String ownerId) {
        Schedule schedule = requireOwnedSchedule(command.getId(), ownerId);
        schedule.setTitle(command.getTitle());
        schedule.setDescription(command.getDescription());
        schedule.setStartTime(command.getStartTime());
        schedule.setEndTime(command.getEndTime());
        schedule.setAllDay(command.isAllDay());
        schedule.setLocation(command.getLocation());
        schedule.setPriority(command.getPriority());
        schedule.setStatus(command.getStatus());
        schedule = scheduleRepository.save(schedule);
        domainLogger.operation("更新日程 scheduleId={} ownerId={} title={}", schedule.getId().getValue(),
                schedule.getOwnerId(), schedule.getTitle());
        return toResult(schedule);
    }

    @Override
    public ScheduleResult findById(String id, String ownerId) {
        return toResult(requireOwnedSchedule(id, ownerId));
    }

    @Override
    public List<ScheduleResult> findRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime) {
        return scheduleRepository.findByOwnerIdAndTimeRange(ownerId, startTime, endTime).stream().map(this::toResult)
                .toList();
    }

    @Override
    public void delete(String id, String ownerId) {
        Schedule schedule = requireOwnedSchedule(id, ownerId);
        scheduleRepository.deleteById(schedule.getId());
        domainLogger.operation("删除日程 scheduleId={} ownerId={}", schedule.getId().getValue(), schedule.getOwnerId());
    }

    private Schedule requireOwnedSchedule(String id, String ownerId) {
        Schedule schedule = scheduleRepository.findById(new ScheduleId(id))
                .orElseThrow(() -> new ScheduleNotFoundException(id));
        if (!schedule.getOwnerId().equals(ownerId)) {
            throw new ScheduleNotBelongToUserException(id);
        }
        return schedule;
    }

    private ScheduleResult toResult(Schedule schedule) {
        return new ScheduleResult(schedule.getId().getValue(), schedule.getOwnerId(), schedule.getTitle(),
                schedule.getDescription(), schedule.getStartTime(), schedule.getEndTime(), schedule.isAllDay(),
                schedule.getLocation(), schedule.getPriority().name(), schedule.getStatus().name());
    }

}
