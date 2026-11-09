package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "创建用户请求")
public class UserCreateInfraRequest implements InfrastructureRequest {

    /** 用户编码。 */
    @NotBlank(message = "用户编码不能为空")
    @Schema(description = "用户编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    /** 用户名。 */
    @NotBlank(message = "用户名不能为空")
    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    /** 密码。 */
    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    /** 邮箱。 */
    @Schema(description = "邮箱")
    private String email;

    /** 手机号。 */
    @Schema(description = "手机号")
    private String mobile;

    /** 角色编码集合。 */
    @Schema(description = "角色编码集合")
    private Set<String> roleIds;

    /** 获取用户编码。 */
    public String getId() {
        return id;
    }

    /** 设置用户编码。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 设置用户名。 */
    public void setUsername(String username) {
        this.username = username;
    }

    /** 获取密码。 */
    public String getPassword() {
        return password;
    }

    /** 设置密码。 */
    public void setPassword(String password) {
        this.password = password;
    }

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
