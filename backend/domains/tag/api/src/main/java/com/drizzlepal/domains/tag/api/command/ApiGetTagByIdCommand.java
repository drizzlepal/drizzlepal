package com.drizzlepal.domains.tag.api.command;

import com.drizzlepal.domains.common.api.command.ApiCommand;

public class ApiGetTagByIdCommand implements ApiCommand {

    private static final long serialVersionUID = 1L;

    private final String id;

    public ApiGetTagByIdCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
