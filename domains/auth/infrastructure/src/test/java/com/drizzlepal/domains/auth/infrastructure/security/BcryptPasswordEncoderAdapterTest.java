package com.drizzlepal.domains.auth.infrastructure.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class BcryptPasswordEncoderAdapterTest {

    private BcryptPasswordEncoderAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new BcryptPasswordEncoderAdapter(new BCryptPasswordEncoder());
    }

    @Test
    void encode_shouldReturnHashedString() {
        String hash = adapter.encode("myPassword123");
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
        assertTrue(hash.length() >= 50);
    }

    @Test
    void matches_shouldReturnTrueForCorrectPassword() {
        String hash = adapter.encode("myPassword123");
        assertTrue(adapter.matches("myPassword123", hash));
    }

    @Test
    void matches_shouldReturnFalseForIncorrectPassword() {
        String hash = adapter.encode("myPassword123");
        assertFalse(adapter.matches("wrongPassword", hash));
    }

}
