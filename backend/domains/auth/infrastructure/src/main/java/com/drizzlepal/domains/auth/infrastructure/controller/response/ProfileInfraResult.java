package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "个人资料响应")
public class ProfileInfraResult implements InfrastructureResponse {

    /** 用户 ID。 */
    @Schema(description = "用户 ID")
    private String userId;

    /** 用户名（登录标识，不可修改）。 */
    @Schema(description = "用户名（登录标识，不可修改）")
    private String username;

    /** 昵称。 */
    @Schema(description = "昵称")
    private String nickname;

    /** 邮箱。 */
    @Schema(description = "邮箱")
    private String email;

    /** 手机号。 */
    @Schema(description = "手机号")
    private String mobile;

    /** 头像 URL。 */
    @Schema(description = "头像 URL")
    private String avatarUrl;

    /** 个人简介。 */
    @Schema(description = "个人简介")
    private String bio;

    /** 注册时间。 */
    @Schema(description = "注册时间")
    private String createdAt;

    /**
     * 构造个人资料响应。
     *
     * @param userId    用户 ID
     * @param username  用户名
     * @param nickname  昵称
     * @param email     邮箱
     * @param mobile    手机号
     * @param avatarUrl 头像 URL
     * @param bio       个人简介
     * @param createdAt 注册时间
     */
    public ProfileInfraResult(String userId, String username, String nickname, String email, String mobile,
            String avatarUrl, String bio, String createdAt) {
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
        this.email = email;
        this.mobile = mobile;
        this.avatarUrl = avatarUrl;
        this.bio = bio;
        this.createdAt = createdAt;
    }

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取昵称。 */
    public String getNickname() {
        return nickname;
    }

    /** 获取邮箱。 */
    public String getEmail() {
        return email;
    }

    /** 获取手机号。 */
    public String getMobile() {
        return mobile;
    }

    /** 获取头像 URL。 */
    public String getAvatarUrl() {
        return avatarUrl;
    }

    /** 获取个人简介。 */
    public String getBio() {
        return bio;
    }

    /** 获取注册时间。 */
    public String getCreatedAt() {
        return createdAt;
    }

}
