package com.drizzlepal.domains.auth.application.admin.result;

public class ResourceResult {

    private final String id;

    private final String type;

    private final String name;

    public ResourceResult(String id, String type, String name) {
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
