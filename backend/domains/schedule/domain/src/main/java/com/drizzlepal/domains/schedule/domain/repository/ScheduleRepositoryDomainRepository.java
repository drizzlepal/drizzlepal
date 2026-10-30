package com.drizzlepal.domains.schedule.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;

public interface ScheduleRepositoryDomainRepository extends DomainRepository {

    ScheduleDomainAggregate save(ScheduleDomainAggregate schedule);

    Optional<ScheduleDomainAggregate> findById(ScheduleIdDomainValueObj id);

    List<ScheduleDomainAggregate> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime,
            List<String> tagIds);

    void deleteById(ScheduleIdDomainValueObj id);

    PageResult<ScheduleDomainAggregate> findPage(int page, int size, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds);

}
