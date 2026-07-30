package com.drizzlepal.domains.auth.application.admin.command;

public class UpdateResourceCommand {

    private final String id;

    private final String type;

    private final String name;

    public UpdateResourceCommand(String id, String type, String name) {
        this.id = id;
        this.type = type;
        this.name = name;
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

}
