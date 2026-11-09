package com.drizzlepal.domains.auth.application.dto;

import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class CreateUserAppDto implements ApplicationDto {

    /**
     * 用户ID
     */
    private final String id;

    /**
     * 用户名
     */
    private final String username;

    /**
     * 密码
     */
    private final String password;

    /**
     * 邮箱
     */
    private final String email;

    /**
     * 手机号
     */
    private final String mobile;

    /**
     * 角色ID集合
     */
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
    public CreateUserAppDto(String id, String username, String password, String email, String mobile,
            Set<String> roleIds) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.mobile = mobile;
        this.roleIds = roleIds;
    }

    /** 获取用户ID。 */
    public String getId() {
        return id;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取密码。 */
    public String getPassword() {
        return password;
    }

    /** 获取邮箱。 */
    public String getEmail() {
        return email;
    }

    /** 获取手机号。 */
    public String getMobile() {
        return mobile;
    }

    /** 获取角色ID集合。 */
    public Set<String> getRoleIds() {
        return roleIds;
    }

}
