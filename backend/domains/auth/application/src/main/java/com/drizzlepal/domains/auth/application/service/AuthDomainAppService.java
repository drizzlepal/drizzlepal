package com.drizzlepal.domains.auth.application.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.exception.AccountLockedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.InactiveUserExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;

public class AuthDomainAppService implements ApplicationService {

    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /** 构造AuthDomainAppService。 */
    public AuthDomainAppService(DomainLogger domainLogger) {
        this.domainLogger = domainLogger;
    }

    /**
     * 认证用户：校验锁定状态、账号状态与密码，并维护连续失败计数与锁定。
     *
     * @param candidate        候选用户
     * @param plainPassword    明文密码
     * @param passwordEncoder  密码编码器
     * @param maxLoginAttempts 允许的最大失败次数（<=0 不锁定）
     * @param lockoutDuration  锁定时长
     * @param now              当前时刻
     * @return 认证成功的用户（失败计数/锁定状态已同步到聚合上，由调用方持久化）
     */
    public UserDomainAggregate authenticate(Optional<UserDomainAggregate> candidate, String plainPassword,
            PasswordEncoderDomainPort passwordEncoder, int maxLoginAttempts, Duration lockoutDuration,
            LocalDateTime now) {
        long start = System.currentTimeMillis();
        if (candidate.isEmpty()) {
            domainLogger.auditEvent(DomainLogger.EVENT_LOGIN_FAIL,
                    Map.of(DomainLogger.FIELD_REASON, "认证失败：用户不存在"));
            throw new AuthenticationFailedExceptionDomainException("用户名或密码错误");
        }
        UserDomainAggregate user = candidate.get();
        if (user.isLocked(now)) {
            domainLogger.auditEvent(DomainLogger.EVENT_LOGIN_LOCKED, Map.of(DomainLogger.FIELD_USER_ID,
                    user.getId().getValue(), DomainLogger.FIELD_REASON, "认证失败：账号已锁定"));
            throw new AccountLockedExceptionDomainException("密码错误次数过多，账号已被锁定");
        }
        ensureUserActive(user);
        if (!user.verifyPassword(plainPassword, passwordEncoder)) {
            user.recordLoginFailure(maxLoginAttempts, lockoutDuration, now);
            domainLogger.auditEvent(DomainLogger.EVENT_LOGIN_FAIL, Map.of(DomainLogger.FIELD_USER_ID,
                    user.getId().getValue(), DomainLogger.FIELD_REASON, "认证失败：密码错误",
                    "failedLoginCount", user.getFailedLoginCount()));
            throw new AuthenticationFailedExceptionDomainException("用户名或密码错误");
        }
        user.recordLoginSuccess();
        domainLogger.trace(start, "认证成功", Map.of("userId", user.getId().getValue()));
        return user;
    }

    /**
     * 校验用户是否处于可用状态，不可用时抛出异常。
     *
     * @param user 待校验用户
     */
    public void ensureUserActive(UserDomainAggregate user) {
        if (user.getStatus() != UserStatusDomainEnum.ACTIVE) {
            domainLogger.auditEvent(DomainLogger.EVENT_LOGIN_FAIL,
                    Map.of(DomainLogger.FIELD_USER_ID, user.getId().getValue(), DomainLogger.FIELD_REASON,
                            "用户状态不可登录", "status", user.getStatus().name()));
            throw new InactiveUserExceptionDomainException("用户当前状态不可登录");
        }
    }

}