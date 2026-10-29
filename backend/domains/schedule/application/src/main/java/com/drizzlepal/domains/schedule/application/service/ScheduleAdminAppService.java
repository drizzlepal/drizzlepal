package com.drizzlepal.domains.schedule.application.service;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;

public interface ScheduleAdminAppService extends ApplicationService {

    ScheduleAppDto findById(String id, String operatorId);

    PageResult<ScheduleAppDto> page(Pageable pageable, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds, String operatorId);

    void delete(String id, String operatorId);

}
