package com.drizzlepal.domains.schedule.api;

import com.drizzlepal.domains.common.api.RpcApi;
import com.drizzlepal.domains.schedule.api.command.CreateScheduleRpcApiCommand;
import com.drizzlepal.domains.schedule.api.command.GetScheduleByIdRpcApiCommand;
import com.drizzlepal.domains.schedule.api.result.ScheduleRpcApiResult;

public interface ScheduleRpcApi extends RpcApi {

    /**
     * 按 ID 查询日程。
     *
     * @param command 查询命令
     * @return 日程结果
     */
    ScheduleRpcApiResult getScheduleById(GetScheduleByIdRpcApiCommand command);

    /**
     * 创建日程。
     *
     * @param command 创建命令
     * @return 日程结果
     */
    ScheduleRpcApiResult createSchedule(CreateScheduleRpcApiCommand command);

}
