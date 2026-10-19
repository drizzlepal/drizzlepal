package com.drizzlepal.domains.schedule.infrastructure.api;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.schedule.api.command.ApiCreateScheduleCommand;
import com.drizzlepal.domains.schedule.api.command.ApiGetScheduleByIdCommand;
import com.drizzlepal.domains.schedule.api.result.ApiScheduleResult;
import com.drizzlepal.domains.schedule.api.result.ApiScheduleTagResult;
import com.drizzlepal.domains.schedule.api.service.ScheduleApiService;
import com.drizzlepal.domains.schedule.application.ScheduleService;
import com.drizzlepal.domains.schedule.application.admin.ScheduleAdminService;
import com.drizzlepal.domains.schedule.application.command.CreateScheduleCommand;
import com.drizzlepal.domains.schedule.application.result.ScheduleResult;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriority;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatus;

@DubboService
public class ScheduleApiServiceFacade extends AbstractApiService implements ScheduleApiService {

    private final ScheduleAdminService scheduleAdminService;

    private final ScheduleService scheduleService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造日程 API 服务门面。
     *
     * @param scheduleAdminService
     *        日程管理服务
     * @param scheduleService
     *        日程应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ScheduleApiServiceFacade(ScheduleAdminService scheduleAdminService, ScheduleService scheduleService,
            TokenContextProvider tokenContextProvider) {
        this.scheduleAdminService = scheduleAdminService;
        this.scheduleService = scheduleService;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ApiScheduleResult getScheduleById(ApiGetScheduleByIdCommand command) {
        return toApiResult(scheduleAdminService.findById(command.getId(), currentOperatorId()));
    }

    @Override
    public ApiScheduleResult createSchedule(ApiCreateScheduleCommand command) {
        CreateScheduleCommand createCommand = new CreateScheduleCommand(command.getTitle(), command.getDescription(),
                command.getStartTime(), command.getEndTime(), command.isAllDay(), command.getLocation(),
                parseEnum(SchedulePriority.class, command.getPriority()),
                parseEnum(ScheduleStatus.class, command.getStatus()), command.getTagIds());
        return toApiResult(scheduleService.create(createCommand, command.getOwnerId()));
    }

    private ApiScheduleResult toApiResult(ScheduleResult result) {
        List<ApiScheduleTagResult> tags = result.getTags().stream()
                .map(tag -> new ApiScheduleTagResult(tag.getId(), tag.getName(), tag.getCategoryIds(), tag.getColor()))
                .toList();
        return new ApiScheduleResult(result.getId(), result.getOwnerId(), result.getTitle(), result.getDescription(),
                result.getStartTime(), result.getEndTime(), result.isAllDay(), result.getLocation(),
                result.getPriority(), result.getStatus(), tags);
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumType, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Enum.valueOf(enumType, value.toUpperCase());
    }

    private String currentOperatorId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}
