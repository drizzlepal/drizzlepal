package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "更新个人资料请求")
public class UpdateProfileInfraRequest implements InfrastructureRequest {

    /** 昵称。 */
    @Size(max = 64, message = "昵称最多 64 字符")
    @Schema(description = "昵称")
    private String nickname;

    /** 邮箱。 */
    @Size(max = 128, message = "邮箱最多 128 字符")
    @Schema(description = "邮箱")
    private String email;

    /** 手机号。 */
    @Size(max = 32, message = "手机号最多 32 字符")
    @Schema(description = "手机号")
    private String mobile;

    /** 个人简介。 */
    @Size(max = 500, message = "个人简介最多 500 字符")
    @Schema(description = "个人简介")
    private String bio;

    /** 获取昵称。 */
    public String getNickname() {
        return nickname;
    }

    /** 设置昵称。 */
    public void setNickname(String nickname) {
        this.nickname = nickname;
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

    /** 获取个人简介。 */
    public String getBio() {
        return bio;
    }

    /** 设置个人简介。 */
    public void setBio(String bio) {
        this.bio = bio;
    }

}
