package com.drizzlepal.domains.schedule.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;

public interface ScheduleRepository extends DomainRepository {

    Schedule save(Schedule schedule);

    Optional<Schedule> findById(ScheduleId id);

    List<Schedule> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime,
            List<String> tagIds);

    void deleteById(ScheduleId id);

    PageResult<Schedule> findPage(int page, int size, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds);

}
