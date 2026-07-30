package com.drizzlepal.domains.auth.infrastructure.security;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Base64;

import org.junit.jupiter.api.Test;

class RandomRefreshTokenGeneratorTest {

    private final RandomRefreshTokenGenerator generator = new RandomRefreshTokenGenerator();

    @Test
    void generate_shouldReturnNonEmptyString() {
        String token = generator.generate();
        assertNotNull(token);
        assertFalse(token.isEmpty());
    }

    @Test
    void generate_shouldReturnBase64UrlString() {
        String token = generator.generate();
        assertDoesNotThrow(() -> Base64.getUrlDecoder().decode(token));
    }

    @Test
    void generate_shouldReturnStringWithoutPadding() {
        String token = generator.generate();
        assertFalse(token.contains("="));
    }

    @Test
    void generate_shouldReturnUniqueValues() {
        String token1 = generator.generate();
        String token2 = generator.generate();
        assertNotEquals(token1, token2);
    }

}
