package com.drizzlepal.domains.auth.infrastructure.port;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.application.port.RefreshTokenGeneratorAppPort;

@Component
public class RandomRefreshTokenGenerator implements RefreshTokenGeneratorAppPort {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

}
