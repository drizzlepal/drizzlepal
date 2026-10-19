package com.drizzlepal.domains.auth.infrastructure.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;

public class BcryptPasswordEncoderAdapter implements PasswordEncoder {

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
