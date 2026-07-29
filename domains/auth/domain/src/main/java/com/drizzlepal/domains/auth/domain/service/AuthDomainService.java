package com.drizzlepal.domains.auth.domain.service;

import java.time.LocalDateTime;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.exception.AuthenticationFailedException;
import com.drizzlepal.domains.auth.domain.exception.InactiveUserException;
import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenException;
import com.drizzlepal.domains.auth.domain.exception.InvalidSessionException;
import com.drizzlepal.domains.auth.domain.model.RefreshToken;
import com.drizzlepal.domains.auth.domain.model.Session;
import com.drizzlepal.domains.auth.domain.model.SessionStatus;
import com.drizzlepal.domains.auth.domain.model.User;
import com.drizzlepal.domains.auth.domain.model.UserStatus;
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

    public void ensureSessionValid(Session session, LocalDateTime now) {
        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new InvalidSessionException("会话已失效");
        }
        if (session.getRevokedAt() != null) {
            throw new InvalidSessionException("会话已撤销");
        }
        if (!session.getExpiresAt().isAfter(now)) {
            throw new InvalidSessionException("会话已过期");
        }
    }

    public void ensureRefreshTokenValid(RefreshToken refreshToken, LocalDateTime now) {
        if (refreshToken.getRevokedAt() != null) {
            throw new InvalidRefreshTokenException("刷新令牌已撤销");
        }
        if (!refreshToken.getExpiresAt().isAfter(now)) {
            throw new InvalidRefreshTokenException("刷新令牌已过期");
        }
    }

}
