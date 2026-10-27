package com.drizzlepal.domains.schedule.api.service;

import com.drizzlepal.domains.common.api.RpcApi;
import com.drizzlepal.domains.schedule.api.command.ApiCreateScheduleCommand;
import com.drizzlepal.domains.schedule.api.command.ApiGetScheduleByIdCommand;
import com.drizzlepal.domains.schedule.api.result.ApiScheduleResult;

public interface ScheduleApiService extends RpcApi {

    ApiScheduleResult getScheduleById(ApiGetScheduleByIdCommand command);

    ApiScheduleResult createSchedule(ApiCreateScheduleCommand command);

}
