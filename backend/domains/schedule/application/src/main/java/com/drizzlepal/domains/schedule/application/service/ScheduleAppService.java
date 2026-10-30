package com.drizzlepal.domains.schedule.application.service;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.schedule.application.dto.CreateScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.UpdateScheduleAppDto;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNodeDomainValueObj;

public interface ScheduleAppService extends ApplicationService {

    ScheduleAppDto create(CreateScheduleAppDto command, String ownerId);

    ScheduleAppDto update(UpdateScheduleAppDto command, String ownerId);

    ScheduleAppDto findById(String id, String ownerId);

    List<ScheduleAppDto> findRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds);

    void delete(String id, String ownerId);

    List<TagCategoryNodeDomainValueObj> getTagTree();

}
