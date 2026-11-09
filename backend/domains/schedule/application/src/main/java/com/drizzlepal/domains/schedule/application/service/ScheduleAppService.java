package com.drizzlepal.domains.schedule.application.service;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.schedule.application.dto.CreateScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.UpdateScheduleAppDto;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNodeDomainValueObj;

public interface ScheduleAppService extends ApplicationService {

    /** 创建日程。 */
    ScheduleAppDto create(CreateScheduleAppDto command, String ownerId);

    /** 更新日程。 */
    ScheduleAppDto update(UpdateScheduleAppDto command, String ownerId);

    /** 按 ID 查找日程。 */
    ScheduleAppDto findById(String id, String ownerId);

    /** 按时间范围查找日程列表。 */
    List<ScheduleAppDto> findRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds);

    /** 按 ID 删除日程。 */
    void delete(String id, String ownerId);

    /** 查找标签类别树。 */
    List<TagCategoryNodeDomainValueObj> getTagTree();

}
