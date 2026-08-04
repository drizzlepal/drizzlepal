package com.drizzlepal.domains.schedule.api.command;

import java.io.Serializable;

public class ApiGetScheduleByIdCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;

    public ApiGetScheduleByIdCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
