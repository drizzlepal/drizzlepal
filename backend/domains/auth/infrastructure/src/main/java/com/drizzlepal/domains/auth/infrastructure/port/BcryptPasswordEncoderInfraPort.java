package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;

public class BcryptPasswordEncoderInfraPort implements PasswordEncoderDomainPort, InfrastructurePort {

    /** BCrypt 密码编码器委托对象。 */
    private final BCryptPasswordEncoder delegate;

    /** 构造BcryptPasswordEncoderInfraPort。 */
    public BcryptPasswordEncoderInfraPort(BCryptPasswordEncoder delegate) {
        this.delegate = delegate;
    }

    @Override
    public String encode(String plainText) {
        return delegate.encode(plainText);
    }

    @Override
    public boolean matches(String plainText, String hash) {
        return delegate.matches(plainText, hash);
    }

}
