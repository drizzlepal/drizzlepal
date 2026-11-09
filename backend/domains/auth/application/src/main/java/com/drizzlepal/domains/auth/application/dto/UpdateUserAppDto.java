package com.drizzlepal.domains.auth.application.dto;

import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UpdateUserAppDto implements ApplicationDto {

    /**
     * 用户ID
     */
    private final String id;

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
     * 构造更新用户命令。
     *
     * @param id
     *        用户ID
     * @param email
     *        邮箱
     * @param mobile
     *        手机号
     * @param roleIds
     *        角色ID集合
     */
    public UpdateUserAppDto(String id, String email, String mobile, Set<String> roleIds) {
        this.id = id;
        this.email = email;
        this.mobile = mobile;
        this.roleIds = roleIds;
    }

    /** 获取用户ID。 */
    public String getId() {
        return id;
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
