package com.drizzlepal.domains.schedule.application.query;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.query.ApplicationQuery;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;

public interface ScheduleQuery extends ApplicationQuery {

    Schedule findById(ScheduleId id);

    PageResult<Schedule> findPage(int page, int size, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds);

}
