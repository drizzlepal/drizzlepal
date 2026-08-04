package com.drizzlepal.domains.schedule.api.service;

import com.drizzlepal.domains.schedule.api.command.ApiGetScheduleByIdCommand;
import com.drizzlepal.domains.schedule.api.result.ApiScheduleResult;

public interface ScheduleApiService {

    ApiScheduleResult getScheduleById(ApiGetScheduleByIdCommand command);

}
