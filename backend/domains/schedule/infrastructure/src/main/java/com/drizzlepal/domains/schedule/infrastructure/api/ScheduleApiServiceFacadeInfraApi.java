package com.drizzlepal.domains.schedule.infrastructure.api;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.schedule.api.ScheduleRpcApi;
import com.drizzlepal.domains.schedule.api.command.CreateScheduleRpcApiCommand;
import com.drizzlepal.domains.schedule.api.command.GetScheduleByIdRpcApiCommand;
import com.drizzlepal.domains.schedule.api.result.ScheduleRpcApiResult;
import com.drizzlepal.domains.schedule.api.result.ScheduleTagRpcApiResult;
import com.drizzlepal.domains.schedule.application.dto.CreateScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;

@DubboService
public class ScheduleApiServiceFacadeInfraApi implements ScheduleRpcApi, InfrastructureApi {

    /**
     * 日程管理应用服务。
     */
    private final ScheduleAdminAppService scheduleAdminService;

    /**
     * 日程应用服务。
     */
    private final ScheduleAppService scheduleService;

    /**
     * 令牌上下文提供者，用于获取当前操作人。
     */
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
    public ScheduleApiServiceFacadeInfraApi(ScheduleAdminAppService scheduleAdminService,
            ScheduleAppService scheduleService, TokenContextProvider tokenContextProvider) {
        this.scheduleAdminService = scheduleAdminService;
        this.scheduleService = scheduleService;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.schedules.detail")
    public ScheduleRpcApiResult getScheduleById(GetScheduleByIdRpcApiCommand command) {
        return toApiResult(scheduleAdminService.findById(command.getId(), currentOperatorId()));
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.schedules.create")
    public ScheduleRpcApiResult createSchedule(CreateScheduleRpcApiCommand command) {
        CreateScheduleAppDto createCommand = new CreateScheduleAppDto(command.getTitle(), command.getDescription(),
                command.getStartTime(), command.getEndTime(), command.isAllDay(), command.getLocation(),
                parseEnum(SchedulePriorityDomainEnum.class, command.getPriority()),
                parseEnum(ScheduleStatusDomainEnum.class, command.getStatus()), command.getTagIds());
        return toApiResult(scheduleService.create(createCommand, command.getOwnerId()));
    }

    private ScheduleRpcApiResult toApiResult(ScheduleAppDto result) {
        List<ScheduleTagRpcApiResult> tags = result.getTags().stream().map(
                tag -> new ScheduleTagRpcApiResult(tag.getId(), tag.getName(), tag.getCategoryIds(), tag.getColor()))
                .toList();
        return new ScheduleRpcApiResult(result.getId(), result.getOwnerId(), result.getTitle(), result.getDescription(),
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
