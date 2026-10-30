package com.drizzlepal.domains.auth.infrastructure.security;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.infrastructure.port.RandomRefreshTokenGeneratorInfraPort;

class RandomRefreshTokenGeneratorTest {

    private final RandomRefreshTokenGeneratorInfraPort generator = new RandomRefreshTokenGeneratorInfraPort();

    @Test
    void generate_shouldReturnNonEmptyString() {
        String token = generator.generate();
        TestIo.output("token", token);
        assertNotNull(token);
        assertFalse(token.isEmpty());
    }

    @Test
    void generate_shouldReturnBase64UrlString() {
        String token = generator.generate();
        TestIo.output("token", token);
        assertDoesNotThrow(() -> Base64.getUrlDecoder().decode(token));
    }

    @Test
    void generate_shouldReturnStringWithoutPadding() {
        String token = generator.generate();
        TestIo.output("token", token);
        assertFalse(token.contains("="));
    }

    @Test
    void generate_shouldReturnUniqueValues() {
        String token1 = generator.generate();
        String token2 = generator.generate();
        TestIo.output("token1", token1);
        TestIo.output("token2", token2);
        assertNotEquals(token1, token2);
    }

}
