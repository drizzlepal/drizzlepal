package com.drizzlepal.domains.auth.infrastructure.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.infrastructure.port.BcryptPasswordEncoderInfraPort;

class BcryptPasswordEncoderAdapterTest {

    private BcryptPasswordEncoderInfraPort adapter;

    @BeforeEach
    void setUp() {
        adapter = new BcryptPasswordEncoderInfraPort(new BCryptPasswordEncoder());
    }

    @Test
    void encode_shouldReturnHashedString() {
        String hash = adapter.encode("myPassword123");
        TestIo.input("rawPassword", "myPassword123");
        TestIo.output("hash", hash);
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
        assertTrue(hash.length() >= 50);
    }

    @Test
    void matches_shouldReturnTrueForCorrectPassword() {
        String hash = adapter.encode("myPassword123");
        TestIo.input("rawPassword", "myPassword123");
        TestIo.input("hash", hash);
        TestIo.output("matches", adapter.matches("myPassword123", hash));
        assertTrue(adapter.matches("myPassword123", hash));
    }

    @Test
    void matches_shouldReturnFalseForIncorrectPassword() {
        String hash = adapter.encode("myPassword123");
        TestIo.input("rawPassword", "wrongPassword");
        TestIo.input("hash", hash);
        TestIo.output("matches", adapter.matches("wrongPassword", hash));
        assertFalse(adapter.matches("wrongPassword", hash));
    }

}
