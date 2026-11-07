package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.application.port.RefreshTokenGeneratorAppPort;

@Component
public class RandomRefreshTokenGeneratorInfraPort implements RefreshTokenGeneratorAppPort, InfrastructurePort {

    /** 刷新令牌随机字节长度。 */
    private static final int TOKEN_BYTES = 32;

    /** 安全随机数生成器。 */
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

}
