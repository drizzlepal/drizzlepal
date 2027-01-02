package com.drizzlepal.domains.schedule.application.service;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;

public interface ScheduleAdminAppService extends ApplicationService {

    /** 按 ID 查找当前登录用户创建的日程。 */
    ScheduleAppDto findById(String id, String operatorId);

    /** 分页查询日程（始终按当前登录用户过滤，忽略 ownerId 入参）。 */
    PageResult<ScheduleAppDto> page(Pageable pageable, String keyword, String ownerId, LocalDateTime startTime,
            LocalDateTime endTime, List<String> tagIds, String operatorId);

    /** 按 ID 删除当前登录用户创建的日程。 */
    void delete(String id, String operatorId);

}
