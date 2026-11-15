package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "修改密码请求")
public class ChangePasswordInfraRequest implements InfrastructureRequest {

    /** 旧密码。 */
    @NotBlank(message = "旧密码不能为空")
    @Schema(description = "旧密码")
    private String oldPassword;

    /** 新密码。 */
    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 64, message = "新密码长度需为 8-64 位")
    @Schema(description = "新密码（8-64 位）")
    private String newPassword;

    /** 获取旧密码。 */
    public String getOldPassword() {
        return oldPassword;
    }

    /** 设置旧密码。 */
    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    /** 获取新密码。 */
    public String getNewPassword() {
        return newPassword;
    }

    /** 设置新密码。 */
    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

}
