package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新个人资料命令（昵称/邮箱/手机号/简介；用户名不可改）。 */
public class UpdateProfileAppDto implements ApplicationDto {

    /** 昵称。 */
    private final String nickname;

    /** 邮箱。 */
    private final String email;

    /** 手机号。 */
    private final String mobile;

    /** 个人简介。 */
    private final String bio;

    /**
     * 构造更新个人资料命令。
     *
     * @param nickname 昵称
     * @param email    邮箱
     * @param mobile   手机号
     * @param bio      个人简介
     */
    public UpdateProfileAppDto(String nickname, String email, String mobile, String bio) {
        this.nickname = nickname;
        this.email = email;
        this.mobile = mobile;
        this.bio = bio;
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

    /** 获取个人简介。 */
    public String getBio() {
        return bio;
    }

}
