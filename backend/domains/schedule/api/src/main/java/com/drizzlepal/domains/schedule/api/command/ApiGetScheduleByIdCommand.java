package com.drizzlepal.domains.schedule.api.command;

import com.drizzlepal.domains.common.api.command.ApiCommand;

public class ApiGetScheduleByIdCommand implements ApiCommand {

    private static final long serialVersionUID = 1L;

    private final String id;

    public ApiGetScheduleByIdCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
