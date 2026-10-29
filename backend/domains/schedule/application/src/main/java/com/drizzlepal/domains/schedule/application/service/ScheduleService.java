package com.drizzlepal.domains.schedule.application.service;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.schedule.application.dto.CreateScheduleCommand;
import com.drizzlepal.domains.schedule.application.dto.ScheduleResult;
import com.drizzlepal.domains.schedule.application.dto.UpdateScheduleCommand;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNode;

public interface ScheduleService extends ApplicationService {

    ScheduleResult create(CreateScheduleCommand command, String ownerId);

    ScheduleResult update(UpdateScheduleCommand command, String ownerId);

    ScheduleResult findById(String id, String ownerId);

    List<ScheduleResult> findRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds);

    void delete(String id, String ownerId);

    List<TagCategoryNode> getTagTree();

}
