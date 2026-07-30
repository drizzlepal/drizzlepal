package com.drizzlepal.domains.auth.application.admin.result;

import java.util.Set;

public class UserResult {

    private final String id;

    private final String username;

    private final String email;

    private final String mobile;

    private final String status;

    private final Set<String> roleIds;

    public UserResult(String id, String username, String email, String mobile, String status, Set<String> roleIds) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.mobile = mobile;
        this.status = status;
        this.roleIds = roleIds;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getMobile() {
        return mobile;
    }

    public String getStatus() {
        return status;
    }

    public Set<String> getRoleIds() {
        return roleIds;
    }

}
