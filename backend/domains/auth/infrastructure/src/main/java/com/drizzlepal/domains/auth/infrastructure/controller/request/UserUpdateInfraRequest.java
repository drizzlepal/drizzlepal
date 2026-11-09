package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "更新用户请求")
public class UserUpdateInfraRequest implements InfrastructureRequest {

    /** 邮箱。 */
    @Schema(description = "邮箱")
    private String email;

    /** 手机号。 */
    @Schema(description = "手机号")
    private String mobile;

    /** 角色编码集合。 */
    @Schema(description = "角色编码集合")
    private Set<String> roleIds;

    /** 获取邮箱。 */
    public String getEmail() {
        return email;
    }

    /** 设置邮箱。 */
    public void setEmail(String email) {
        this.email = email;
    }

    /** 获取手机号。 */
    public String getMobile() {
        return mobile;
    }

    /** 设置手机号。 */
    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    /** 获取角色编码集合。 */
    public Set<String> getRoleIds() {
        return roleIds;
    }

    /** 设置角色编码集合。 */
    public void setRoleIds(Set<String> roleIds) {
        this.roleIds = roleIds;
    }

}
