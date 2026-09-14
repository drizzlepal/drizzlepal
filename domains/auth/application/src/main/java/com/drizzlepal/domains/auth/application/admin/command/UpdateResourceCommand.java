package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class UpdateResourceCommand extends AbstractApplicationCommand {

    private final String id;

    private final String type;

    private final String name;

    private final String tagId;

    public UpdateResourceCommand(String id, String type, String name, String tagId) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.tagId = tagId;
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public String getTagId() {
        return tagId;
    }

}
