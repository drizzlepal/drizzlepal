package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import java.time.LocalDateTime;

/** 个人资料查询结果。 */
public class ProfileAppDto implements ApplicationDto {

    /** 用户 ID。 */
    private final String userId;

    /** 用户名（登录标识，不可修改）。 */
    private final String username;

    /** 昵称。 */
    private final String nickname;

    /** 邮箱。 */
    private final String email;

    /** 手机号。 */
    private final String mobile;

    /** 头像 URL。 */
    private final String avatarUrl;

    /** 个人简介。 */
    private final String bio;

    /** 注册时间。 */
    private final LocalDateTime createdAt;

    /**
     * 构造个人资料查询结果。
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
    public ProfileAppDto(String userId, String username, String nickname, String email, String mobile,
            String avatarUrl, String bio, LocalDateTime createdAt) {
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
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
