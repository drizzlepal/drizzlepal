package com.drizzlepal.domains.schedule.api.command;

import com.drizzlepal.domains.common.api.command.AbstractApiCommand;

public class ApiGetScheduleByIdCommand extends AbstractApiCommand {

    private static final long serialVersionUID = 1L;

    private final String id;

    public ApiGetScheduleByIdCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
