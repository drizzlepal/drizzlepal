package com.drizzlepal.domains.auth.infrastructure.port;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;

public class BcryptPasswordEncoderAdapter implements PasswordEncoderDomainPort {

    private final BCryptPasswordEncoder delegate;

    public BcryptPasswordEncoderAdapter(BCryptPasswordEncoder delegate) {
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
