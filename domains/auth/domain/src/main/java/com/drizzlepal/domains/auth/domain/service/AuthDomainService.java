package com.drizzlepal.domains.auth.domain.service;

import com.drizzlepal.domains.common.domain.service.AbstractDomainService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.exception.AccountLockedException;
import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedException;
import com.drizzlepal.domains.auth.domain.exception.InactiveUserException;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;

public class AuthDomainService extends AbstractDomainService {

    private final DomainLogger domainLogger;

    public AuthDomainService(DomainLogger domainLogger) {
        this.domainLogger = domainLogger;
    }

    /**
     * 认证用户：校验锁定状态、账号状态与密码，并维护连续失败计数与锁定。
     *
     * @param candidate
     *        候选用户
     * @param plainPassword
     *        明文密码
     * @param passwordEncoder
     *        密码编码器
     * @param maxLoginAttempts
     *        允许的最大失败次数（<=0 不锁定）
     * @param lockoutDuration
     *        锁定时长
     * @param now
     *        当前时刻
     * @return 认证成功的用户（失败计数/锁定状态已同步到聚合上，由调用方持久化）
     */
    public User authenticate(Optional<User> candidate, String plainPassword, PasswordEncoder passwordEncoder,
            int maxLoginAttempts, Duration lockoutDuration, LocalDateTime now) {
        if (candidate.isEmpty()) {
            domainLogger.audit("认证失败：用户不存在");
            throw new AuthenticationFailedException("用户名或密码错误");
        }
        User user = candidate.get();
        if (user.isLocked(now)) {
            domainLogger.audit("认证失败：账号已锁定 userId={}", user.getId().getValue());
            throw new AccountLockedException("密码错误次数过多，账号已被锁定");
        }
        ensureUserActive(user);
        if (!user.verifyPassword(plainPassword, passwordEncoder)) {
            user.recordLoginFailure(maxLoginAttempts, lockoutDuration, now);
            domainLogger.audit("认证失败：密码错误 userId={} failedLoginCount={}", user.getId().getValue(),
                    user.getFailedLoginCount());
            throw new AuthenticationFailedException("用户名或密码错误");
        }
        user.recordLoginSuccess();
        domainLogger.operation("认证成功 userId={}", user.getId().getValue());
        return user;
    }

    /**
     * 校验用户是否处于可用状态，不可用时抛出异常。
     *
     * @param user
     *        待校验用户
     */
    public void ensureUserActive(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            domainLogger.audit("用户状态不可登录 userId={} status={}", user.getId().getValue(), user.getStatus());
            throw new InactiveUserException("用户当前状态不可登录");
        }
    }

}