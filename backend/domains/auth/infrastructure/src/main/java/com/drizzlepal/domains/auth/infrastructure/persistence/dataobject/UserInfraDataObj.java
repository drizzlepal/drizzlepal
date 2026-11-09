package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("users")
public class UserInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 用户名。 */
    private String username;

    /** 密码哈希。 */
    private String passwordHash;

    /** 邮箱。 */
    private String email;

    /** 手机号。 */
    private String mobile;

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

}
