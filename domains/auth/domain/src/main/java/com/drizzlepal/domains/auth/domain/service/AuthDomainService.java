package com.drizzlepal.domains.auth.domain.service;

import java.util.Optional;

import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedException;
import com.drizzlepal.domains.auth.domain.exception.InactiveUserException;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;

public class AuthDomainService {

    public User authenticate(Optional<User> candidate, String plainPassword, PasswordEncoder passwordEncoder) {
        if (candidate.isEmpty()) {
            throw new AuthenticationFailedException("用户名或密码错误");
        }
        User user = candidate.get();
        ensureUserActive(user);
        if (!user.verifyPassword(plainPassword, passwordEncoder)) {
            throw new AuthenticationFailedException("用户名或密码错误");
        }
        return user;
    }

    public void ensureUserActive(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new InactiveUserException("用户当前状态不可登录");
        }
    }

}
