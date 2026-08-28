package com.drizzlepal.domains.schedule.infrastructure.api;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.schedule.api.command.ApiGetScheduleByIdCommand;
import com.drizzlepal.domains.schedule.api.result.ApiScheduleResult;
import com.drizzlepal.domains.schedule.api.result.ApiScheduleTagResult;
import com.drizzlepal.domains.schedule.api.service.ScheduleApiService;
import com.drizzlepal.domains.schedule.application.admin.ScheduleAdminService;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;

@DubboService
public class ScheduleApiServiceFacade extends AbstractApiService implements ScheduleApiService {

    private final ScheduleAdminService scheduleAdminService;

    public ScheduleApiServiceFacade(ScheduleAdminService scheduleAdminService) {
        this.scheduleAdminService = scheduleAdminService;
    }

    @Override
    public ApiScheduleResult getScheduleById(ApiGetScheduleByIdCommand command) {
        ScheduleResult result = scheduleAdminService.findById(command.getId());
        List<ApiScheduleTagResult> tags = result.getTags().stream()
                .map(tag -> new ApiScheduleTagResult(tag.getId(), tag.getName(), tag.getCategoryId(), tag.getColor()))
                .toList();
        return new ApiScheduleResult(result.getId(), result.getOwnerId(), result.getTitle(), result.getDescription(),
                result.getStartTime(), result.getEndTime(), result.isAllDay(), result.getLocation(),
                result.getPriority(), result.getStatus(), tags);
    }

}
