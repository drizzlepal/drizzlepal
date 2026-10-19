package com.drizzlepal.domains.tag.api.command;

import com.drizzlepal.domains.common.api.command.AbstractApiCommand;

public class ApiGetTagByIdCommand extends AbstractApiCommand {

    private static final long serialVersionUID = 1L;

    private final String id;

    public ApiGetTagByIdCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
