package com.drizzlepal.domains.schedule.api;

import com.drizzlepal.domains.common.api.RpcApi;
import com.drizzlepal.domains.schedule.api.command.CreateScheduleRpcApiCommand;
import com.drizzlepal.domains.schedule.api.command.GetScheduleByIdRpcApiCommand;
import com.drizzlepal.domains.schedule.api.result.ScheduleRpcApiResult;

public interface ScheduleRpcApi extends RpcApi {

    ScheduleRpcApiResult getScheduleById(GetScheduleByIdRpcApiCommand command);

    ScheduleRpcApiResult createSchedule(CreateScheduleRpcApiCommand command);

}
