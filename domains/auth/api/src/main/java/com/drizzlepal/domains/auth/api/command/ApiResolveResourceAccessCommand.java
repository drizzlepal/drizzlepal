package com.drizzlepal.domains.auth.api.command;

import java.io.Serializable;

public class ApiResolveResourceAccessCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String userId;

    private final String resourceId;

    public ApiResolveResourceAccessCommand(String userId, String resourceId) {
        this.userId = userId;
        this.resourceId = resourceId;
    }

    public String getUserId() {
        return userId;
    }

    public String getResourceId() {
        return resourceId;
    }

}
