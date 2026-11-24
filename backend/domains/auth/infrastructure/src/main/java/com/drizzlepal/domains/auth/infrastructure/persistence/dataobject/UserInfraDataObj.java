package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("auth.users")
public class UserInfraDataObj extends BaseAuditDO {

    /** 用户名。 */
    private String username;

    /** 密码哈希。 */
    private String passwordHash;

    /** 邮箱。 */
    private String email;

    /** 手机号。 */
    private String mobile;

    /** 昵称（可空，缺省渲染回退 username）。 */
    private String nickname;

    /** 头像 URL（可空，MinIO 对象访问地址）。 */
    private String avatarUrl;

    /** 个人简介（可空）。 */
    private String bio;

    /** 用户状态。 */
    private String status;

    /** 失败登录次数。 */
    private Integer failedLoginCount;

    /** 是否内置。 */
    private Boolean builtIn;

    /** 锁定截止时间。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime lockoutUntil;

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 设置用户名。 */
    public void setUsername(String username) {
        this.username = username;
    }

    /** 获取密码哈希。 */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** 设置密码哈希。 */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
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

    /** 获取用户状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置用户状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取失败登录次数。 */
    public Integer getFailedLoginCount() {
        return failedLoginCount;
    }

    /** 设置失败登录次数。 */
    public void setFailedLoginCount(Integer failedLoginCount) {
        this.failedLoginCount = failedLoginCount;
    }

    /** 获取是否内置。 */
    public Boolean getBuiltIn() {
        return builtIn;
    }

    /** 设置是否内置。 */
    public void setBuiltIn(Boolean builtIn) {
        this.builtIn = builtIn;
    }

    /** 获取锁定截止时间。 */
    public LocalDateTime getLockoutUntil() {
        return lockoutUntil;
    }

    /** 设置锁定截止时间。 */
    public void setLockoutUntil(LocalDateTime lockoutUntil) {
        this.lockoutUntil = lockoutUntil;
    }

    /** 获取昵称。 */
    public String getNickname() {
        return nickname;
    }

    /** 设置昵称。 */
    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    /** 获取头像 URL。 */
    public String getAvatarUrl() {
        return avatarUrl;
    }

    /** 设置头像 URL。 */
    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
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
