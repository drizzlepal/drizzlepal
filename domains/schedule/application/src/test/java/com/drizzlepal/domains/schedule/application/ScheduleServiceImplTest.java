package com.drizzlepal.domains.schedule.application;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.schedule.application.command.CreateScheduleCommand;
import com.drizzlepal.domains.schedule.application.command.UpdateScheduleCommand;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotBelongToUserException;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriority;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatus;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class ScheduleServiceImplTest {

    private InMemoryScheduleRepository scheduleRepository;

    private ScheduleService service;

    @BeforeEach
    void setUp() {
        scheduleRepository = new InMemoryScheduleRepository();
        service = new ScheduleServiceImpl(scheduleRepository, mock(DomainLogger.class));
    }

    @Test
    void create_shouldCreateSchedule() {
        LocalDateTime startTime = LocalDateTime.of(2026, 8, 4, 9, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 8, 4, 10, 0);

        var result = service.create(new CreateScheduleCommand("评审会议", "讨论排期", startTime, endTime, false, "会议室 A",
                SchedulePriority.HIGH, ScheduleStatus.PENDING), "user-1");

        TestIo.input("ownerId", "user-1");
        TestIo.output("title", result.getTitle());
        assertEquals("user-1", result.getOwnerId());
        assertEquals("评审会议", result.getTitle());
    }

    @Test
    void update_shouldModifyOwnedSchedule() {
        scheduleRepository.save(schedule("sch-1", "user-1", "旧标题", 9, 10));

        var result = service.update(new UpdateScheduleCommand("sch-1", "新标题", "更新描述",
                LocalDateTime.of(2026, 8, 4, 10, 0), LocalDateTime.of(2026, 8, 4, 11, 0), false, "线上",
                SchedulePriority.MEDIUM, ScheduleStatus.IN_PROGRESS), "user-1");

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("title", result.getTitle());
        assertEquals("新标题", result.getTitle());
        assertEquals("IN_PROGRESS", result.getStatus());
    }

    @Test
    void findRange_shouldReturnOnlyOwnerSchedules() {
        scheduleRepository.save(schedule("sch-1", "user-1", "我的日程", 9, 10));
        scheduleRepository.save(schedule("sch-2", "user-2", "别人的日程", 9, 10));

        var result = service.findRange("user-1", LocalDateTime.of(2026, 8, 4, 8, 0),
                LocalDateTime.of(2026, 8, 4, 12, 0));

        TestIo.input("ownerId", "user-1");
        TestIo.output("count", result.size());
        assertEquals(1, result.size());
        assertEquals("我的日程", result.get(0).getTitle());
    }

    @Test
    void delete_shouldRejectOtherOwner() {
        scheduleRepository.save(schedule("sch-1", "user-1", "我的日程", 9, 10));

        TestIo.input("scheduleId", "sch-1");
        TestIo.input("ownerId", "user-2");
        TestIo.output("exception", ScheduleNotBelongToUserException.class.getSimpleName());
        assertThrows(ScheduleNotBelongToUserException.class, () -> service.delete("sch-1", "user-2"));
    }

    private Schedule schedule(String id, String ownerId, String title, int startHour, int endHour) {
        return new Schedule(new ScheduleId(id), ownerId, title, null, LocalDateTime.of(2026, 8, 4, startHour, 0),
                LocalDateTime.of(2026, 8, 4, endHour, 0), false, null, SchedulePriority.MEDIUM, ScheduleStatus.PENDING);
    }

    private static class InMemoryScheduleRepository implements ScheduleRepository {

        private final List<Schedule> store = new ArrayList<>();

        @Override
        public Schedule save(Schedule schedule) {
            store.removeIf(it -> it.getId().equals(schedule.getId()));
            store.add(schedule);
            return schedule;
        }

        @Override
        public Optional<Schedule> findById(ScheduleId id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst();
        }

        @Override
        public List<Schedule> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime,
                LocalDateTime endTime) {
            return store.stream().filter(it -> it.getOwnerId().equals(ownerId))
                    .filter(it -> endTime == null || !it.getStartTime().isAfter(endTime))
                    .filter(it -> startTime == null || !it.getEndTime().isBefore(startTime)).toList();
        }

        @Override
        public void deleteById(ScheduleId id) {
            store.removeIf(it -> it.getId().equals(id));
        }

    }

}
