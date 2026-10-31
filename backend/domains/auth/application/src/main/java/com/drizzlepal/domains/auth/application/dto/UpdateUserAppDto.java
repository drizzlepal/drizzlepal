package com.drizzlepal.domains.auth.application.dto;

import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UpdateUserAppDto implements ApplicationDto {

    private final String id;

    private final String email;

    private final String mobile;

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

    public String getId() {
        return id;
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
