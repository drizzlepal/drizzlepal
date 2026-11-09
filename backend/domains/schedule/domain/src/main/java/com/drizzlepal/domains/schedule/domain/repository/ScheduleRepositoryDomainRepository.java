package com.drizzlepal.domains.schedule.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;

public interface ScheduleRepositoryDomainRepository extends DomainRepository {

    /** 保存日程。 */
    ScheduleDomainAggregate save(ScheduleDomainAggregate schedule);

    /** 按 ID 查找日程。 */
    Optional<ScheduleDomainAggregate> findById(ScheduleIdDomainValueObj id);

    /** 按所属用户和时间范围查找日程列表。 */
    List<ScheduleDomainAggregate> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds);

    /** 按 ID 删除日程。 */
    void deleteById(ScheduleIdDomainValueObj id);

    /** 分页查找日程。 */
    PageResult<ScheduleDomainAggregate> findPage(int page, int size, String keyword, String ownerId,
            LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds);

}
