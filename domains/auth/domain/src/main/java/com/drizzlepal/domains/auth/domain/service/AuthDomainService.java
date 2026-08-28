package com.drizzlepal.domains.auth.domain.service;

import com.drizzlepal.domains.common.domain.service.AbstractDomainService;

import java.util.Optional;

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

    public User authenticate(Optional<User> candidate, String plainPassword, PasswordEncoder passwordEncoder) {
        if (candidate.isEmpty()) {
            domainLogger.audit("认证失败：用户不存在");
            throw new AuthenticationFailedException("用户名或密码错误");
        }
        User user = candidate.get();
        ensureUserActive(user);
        if (!user.verifyPassword(plainPassword, passwordEncoder)) {
            domainLogger.audit("认证失败：密码错误 userId={}", user.getId().getValue());
            throw new AuthenticationFailedException("用户名或密码错误");
        }
        domainLogger.operation("认证成功 userId={}", user.getId().getValue());
        return user;
    }

    public void ensureUserActive(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            domainLogger.audit("用户状态不可登录 userId={} status={}", user.getId().getValue(), user.getStatus());
            throw new InactiveUserException("用户当前状态不可登录");
        }
    }

}
