package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

import java.util.Set;

public class CreateUserCommand extends AbstractApplicationCommand {

    private final String id;

    private final String username;

    private final String password;

    private final String email;

    private final String mobile;

    private final String status;

    private final Set<String> roleIds;

    public CreateUserCommand(String id, String username, String password, String email, String mobile, String status,
            Set<String> roleIds) {
        this.id = id;
        this.username = username;
        this.password = password;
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

    public String getPassword() {
        return password;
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
