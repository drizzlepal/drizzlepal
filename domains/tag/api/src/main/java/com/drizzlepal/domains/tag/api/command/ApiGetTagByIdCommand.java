package com.drizzlepal.domains.tag.api.command;

import java.io.Serializable;

public class ApiGetTagByIdCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;

    public ApiGetTagByIdCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
