package com.drizzlepal.domains.tag.api.command;

public class ApiGetTagByIdCommand {

    private final String id;

    public ApiGetTagByIdCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
