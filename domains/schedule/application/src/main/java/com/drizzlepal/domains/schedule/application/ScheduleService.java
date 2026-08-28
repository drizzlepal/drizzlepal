package com.drizzlepal.domains.schedule.application;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.schedule.application.command.CreateScheduleCommand;
import com.drizzlepal.domains.schedule.application.command.UpdateScheduleCommand;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNode;

public interface ScheduleService extends ApplicationService {

    ScheduleResult create(CreateScheduleCommand command, String ownerId);

    ScheduleResult update(UpdateScheduleCommand command, String ownerId);

    ScheduleResult findById(String id, String ownerId);

    List<ScheduleResult> findRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds);

    void delete(String id, String ownerId);

    List<TagCategoryNode> getTagTree();

}
