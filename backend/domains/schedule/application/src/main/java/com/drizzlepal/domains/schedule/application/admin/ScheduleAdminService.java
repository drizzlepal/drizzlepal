package com.drizzlepal.domains.schedule.application.admin;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;

public interface ScheduleAdminService extends ApplicationService {

    ScheduleResult findById(String id, String operatorId);

    PageResult<ScheduleResult> page(Pageable pageable, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds, String operatorId);

    void delete(String id, String operatorId);

}
