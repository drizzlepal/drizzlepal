package com.drizzlepal.domains.schedule.application.query;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;

public interface ScheduleQuery {

    Schedule findById(ScheduleId id);

    PageResult<Schedule> findPage(int page, int size, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime);

}
