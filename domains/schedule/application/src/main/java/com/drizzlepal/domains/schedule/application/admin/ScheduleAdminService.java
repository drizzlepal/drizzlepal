package com.drizzlepal.domains.schedule.application.admin;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;

public interface ScheduleAdminService {

    ScheduleResult findById(String id);

    PageResult<ScheduleResult> page(Pageable pageable, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime);

    void delete(String id);

}
