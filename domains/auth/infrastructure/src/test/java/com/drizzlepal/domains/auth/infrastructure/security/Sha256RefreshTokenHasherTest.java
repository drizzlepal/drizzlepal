package com.drizzlepal.domains.auth.infrastructure.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class Sha256RefreshTokenHasherTest {

    private final Sha256RefreshTokenHasher hasher = new Sha256RefreshTokenHasher();

    @Test
    void hash_shouldReturn64CharacterHexString() {
        String hash = hasher.hash("test-token");
        assertNotNull(hash);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"));
    }

    @Test
    void hash_shouldReturnSameOutputForSameInput() {
        String input = "my-refresh-token-123";
        String hash1 = hasher.hash(input);
        String hash2 = hasher.hash(input);
        assertEquals(hash1, hash2);
    }

    @Test
    void hash_shouldReturnDifferentOutputForDifferentInputs() {
        String hash1 = hasher.hash("token-a");
        String hash2 = hasher.hash("token-b");
        assertNotEquals(hash1, hash2);
    }

    @Test
    void hash_shouldHandleEmptyString() {
        String hash = hasher.hash("");
        assertNotNull(hash);
        assertEquals(64, hash.length());
    }

}
