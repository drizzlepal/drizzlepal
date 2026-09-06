package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.InvalidPasswordException;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class User extends AbstractAuditableAggregate {

    /**
     * 用户id
     */
    private UserId id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private Password password;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 手机号
     */
    private String mobile;

    /**
     * 角色id集合
     */
    private Set<RoleId> roleIds;

    /**
     * 状态
     */
    private UserStatus status;

    /**
     * 连续登录失败次数
     */
    private int failedLoginCount;

    /**
     * 密码错误锁定截止时间（null 表示未锁定）
     */
    private LocalDateTime lockoutUntil;

    public User(UserId id, String username, Password password, String email, String mobile, Set<RoleId> roleIds,
            UserStatus status) {
        this(id, username, password, email, mobile, roleIds, status, 0, null);
    }

    public User(UserId id, String username, Password password, String email, String mobile, Set<RoleId> roleIds,
            UserStatus status, int failedLoginCount, LocalDateTime lockoutUntil) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.mobile = mobile;
        this.roleIds = roleIds;
        this.status = status;
        this.failedLoginCount = failedLoginCount;
        this.lockoutUntil = lockoutUntil;
    }

    public UserId getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public Password getPassword() {
        return password;
    }

    public String getEmail() {
        return email;
    }

    public String getMobile() {
        return mobile;
    }

    public Set<RoleId> getRoleIds() {
        return roleIds;
    }

    public UserStatus getStatus() {
        return status;
    }

    public int getFailedLoginCount() {
        return failedLoginCount;
    }

    public LocalDateTime getLockoutUntil() {
        return lockoutUntil;
    }

    /**
     * 当前时刻是否处于锁定状态
     */
    public boolean isLocked(LocalDateTime now) {
        return lockoutUntil != null && now.isBefore(lockoutUntil);
    }

    /**
     * 记录一次登录失败：失败次数 +1，达到阈值后锁定并在下次成功登录或锁定到期前持续生效。
     *
     * @param maxAttempts
     *        允许的最大失败次数（<=0 视为不锁定）
     * @param lockoutDuration
     *        锁定时长
     * @param now
     *        当前时刻
     */
    public void recordLoginFailure(int maxAttempts, Duration lockoutDuration, LocalDateTime now) {
        failedLoginCount = failedLoginCount + 1;
        if (maxAttempts > 0 && failedLoginCount >= maxAttempts) {
            lockoutUntil = now.plus(lockoutDuration);
            failedLoginCount = 0;
        }
    }

    /**
     * 记录一次登录成功：清零失败次数并接触锁定。
     */
    public void recordLoginSuccess() {
        failedLoginCount = 0;
        lockoutUntil = null;
    }

    /**
     * 修改密码
     * 
     * @param oldPlainText
     *        旧密码
     * @param newPlainText
     *        新密码
     * @param encoder
     *        密码编码器
     */
    public void changePassword(String oldPlainText, String newPlainText, PasswordEncoder encoder) {
        if (!password.matches(oldPlainText, encoder)) {
            throw new InvalidPasswordException("原密码不正确");
        }
        this.password = Password.fromPlainText(newPlainText, encoder);
    }

    /**
     * 验证密码
     * 
     * @param plainText
     *        明文密码
     * @param encoder
     *        密码编码器
     * @return 验证结果
     */
    public boolean verifyPassword(String plainText, PasswordEncoder encoder) {
        return password.matches(plainText, encoder);
    }

}
