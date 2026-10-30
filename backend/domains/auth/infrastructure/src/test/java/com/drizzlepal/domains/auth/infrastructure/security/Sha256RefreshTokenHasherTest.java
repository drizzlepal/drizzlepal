package com.drizzlepal.domains.auth.infrastructure.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.infrastructure.port.Sha256RefreshTokenHasherInfraPort;

class Sha256RefreshTokenHasherTest {

    private final Sha256RefreshTokenHasherInfraPort hasher = new Sha256RefreshTokenHasherInfraPort();

    @Test
    void hash_shouldReturn64CharacterHexString() {
        String hash = hasher.hash("test-token");
        TestIo.input("rawToken", "test-token");
        TestIo.output("hash", hash);
        assertNotNull(hash);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"));
    }

    @Test
    void hash_shouldReturnSameOutputForSameInput() {
        String input = "my-refresh-token-123";
        String hash1 = hasher.hash(input);
        String hash2 = hasher.hash(input);
        TestIo.input("rawToken", input);
        TestIo.output("hash1", hash1);
        TestIo.output("hash2", hash2);
        assertEquals(hash1, hash2);
    }

    @Test
    void hash_shouldReturnDifferentOutputForDifferentInputs() {
        String hash1 = hasher.hash("token-a");
        String hash2 = hasher.hash("token-b");
        TestIo.input("rawTokenA", "token-a");
        TestIo.input("rawTokenB", "token-b");
        TestIo.output("hashA", hash1);
        TestIo.output("hashB", hash2);
        assertNotEquals(hash1, hash2);
    }

    @Test
    void hash_shouldHandleEmptyString() {
        String hash = hasher.hash("");
        TestIo.input("rawToken", "");
        TestIo.output("hash", hash);
        assertNotNull(hash);
        assertEquals(64, hash.length());
    }

}
