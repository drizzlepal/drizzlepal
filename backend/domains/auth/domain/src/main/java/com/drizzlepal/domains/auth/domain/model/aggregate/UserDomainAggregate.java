package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.InvalidPasswordExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class UserDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 用户id
     */
    private UserIdDomainValueObj id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private PasswordDomainValueObj password;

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
    private Set<RoleIdDomainValueObj> roleIds;

    /**
     * 状态
     */
    private UserStatusDomainEnum status;

    /**
     * 连续登录失败次数
     */
    private int failedLoginCount;

    /**
     * 密码错误锁定截止时间（null 表示未锁定）
     */
    private LocalDateTime lockoutUntil;

    /**
     * 系统内置标记：内置实体禁止删除且主键不可变
     */
    private boolean builtIn;

    /**
     * 构造用户聚合根（默认失败计数与锁定状态）。
     *
     * @param id
     *        用户ID
     * @param username
     *        用户名
     * @param password
     *        密码
     * @param email
     *        邮箱
     * @param mobile
     *        手机号
     * @param roleIds
     *        角色ID集合
     * @param status
     *        用户状态
     */
    public UserDomainAggregate(UserIdDomainValueObj id, String username, PasswordDomainValueObj password, String email,
            String mobile, Set<RoleIdDomainValueObj> roleIds, UserStatusDomainEnum status) {
        this(id, username, password, email, mobile, roleIds, status, 0, null);
    }

    /**
     * 构造用户聚合根。
     *
     * @param id
     *        用户ID
     * @param username
     *        用户名
     * @param password
     *        密码
     * @param email
     *        邮箱
     * @param mobile
     *        手机号
     * @param roleIds
     *        角色ID集合
     * @param status
     *        用户状态
     * @param failedLoginCount
     *        连续登录失败次数
     * @param lockoutUntil
     *        密码错误锁定截止时间（null表示未锁定）
     */
    public UserDomainAggregate(UserIdDomainValueObj id, String username, PasswordDomainValueObj password, String email,
            String mobile, Set<RoleIdDomainValueObj> roleIds, UserStatusDomainEnum status, int failedLoginCount,
            LocalDateTime lockoutUntil) {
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

    /** 获取用户 ID。 */
    public UserIdDomainValueObj getId() {
        return id;
    }

    /** 是否系统内置实体。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /** 设置系统内置标记。 */
    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取密码值对象。 */
    public PasswordDomainValueObj getPassword() {
        return password;
    }

    /** 获取邮箱。 */
    public String getEmail() {
        return email;
    }

    /** 获取手机号。 */
    public String getMobile() {
        return mobile;
    }

    /** 获取角色 ID 集合。 */
    public Set<RoleIdDomainValueObj> getRoleIds() {
        return roleIds;
    }

    /** 获取用户状态。 */
    public UserStatusDomainEnum getStatus() {
        return status;
    }

    /**
     * 启用用户：停用 → 启用；已启用时幂等。
     */
    public void activate() {
        requireStatusIn(UserStatusDomainEnum.INACTIVE, "启用");
        this.status = UserStatusDomainEnum.ACTIVE;
    }

    /**
     * 停用用户：启用或锁定 → 停用；已停用时幂等。已删除（软删除）状态为终态，不允许转入。
     */
    public void deactivate() {
        requireStatusIn(UserStatusDomainEnum.ACTIVE, UserStatusDomainEnum.LOCKED, "停用");
        this.status = UserStatusDomainEnum.INACTIVE;
    }

    /**
     * 锁定用户：启用 → 锁定；已锁定时幂等。
     */
    public void lock() {
        requireStatusIn(UserStatusDomainEnum.ACTIVE, "锁定");
        this.status = UserStatusDomainEnum.LOCKED;
    }

    /**
     * 解锁用户：锁定 → 启用；已启用时幂等。
     */
    public void unlock() {
        requireStatusIn(UserStatusDomainEnum.LOCKED, "解锁");
        this.status = UserStatusDomainEnum.ACTIVE;
    }

    /** 获取连续登录失败次数。 */
    public int getFailedLoginCount() {
        return failedLoginCount;
    }

    /** 获取锁定截止时间。 */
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

    private void requireStatusIn(UserStatusDomainEnum allowedFrom, String action) {
        requireStatusIn(new UserStatusDomainEnum[]{ allowedFrom }, action);
    }

    private void requireStatusIn(UserStatusDomainEnum allowedFrom1, UserStatusDomainEnum allowedFrom2, String action) {
        requireStatusIn(new UserStatusDomainEnum[]{ allowedFrom1, allowedFrom2 }, action);
    }

    private void requireStatusIn(UserStatusDomainEnum[] allowedFrom, String action) {
        for (UserStatusDomainEnum s : allowedFrom) {
            if (this.status == s) {
                return;
            }
        }
        throw new IllegalStateTransitionException(
                String.format("非法状态迁移：用户 %s 当前状态 %s 不允许执行 %s 操作", id.getValue(), this.status, action));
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
    public void changePassword(String oldPlainText, String newPlainText, PasswordEncoderDomainPort encoder) {
        if (!password.matches(oldPlainText, encoder)) {
            throw new InvalidPasswordExceptionDomainException("原密码不正确");
        }
        this.password = PasswordDomainValueObj.fromPlainText(newPlainText, encoder);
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
    public boolean verifyPassword(String plainText, PasswordEncoderDomainPort encoder) {
        return password.matches(plainText, encoder);
    }

}
