package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

import java.util.Set;

public class CreateUserCommand extends AbstractApplicationCommand {

    private final String id;

    private final String username;

    private final String password;

    private final String email;

    private final String mobile;

    private final Set<String> roleIds;

    /**
     * 构造创建用户命令。
     *
     * @param id
     *        用户ID
     * @param username
     *        用户名
     * @param password
     *        密码
     * @param email
     *        邮箱
     * @param mobile
     *        手机号
     * @param roleIds
     *        角色ID集合
     */
    public CreateUserCommand(String id, String username, String password, String email, String mobile,
            Set<String> roleIds) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.mobile = mobile;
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

    public Set<String> getRoleIds() {
        return roleIds;
    }

}
