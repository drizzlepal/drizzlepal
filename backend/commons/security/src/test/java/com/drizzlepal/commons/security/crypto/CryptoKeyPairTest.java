package com.drizzlepal.commons.security.crypto;

import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;

import static org.junit.jupiter.api.Assertions.*;

class CryptoKeyPairTest {

    @Test
    void testKeyPairNotNull() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair keyPair = kpg.generateKeyPair();

        CryptoKeyPair cryptoKeyPair = new CryptoKeyPair(keyPair);
        assertNotNull(cryptoKeyPair.getPublicKey());
        assertNotNull(cryptoKeyPair.getPrivateKey());
    }

    @Test
    void testPublicKeyBase64() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair keyPair = kpg.generateKeyPair();

        CryptoKeyPair cryptoKeyPair = new CryptoKeyPair(keyPair);
        String publicKeyBase64 = cryptoKeyPair.getPublicKeyBase64();
        assertNotNull(publicKeyBase64);
        assertTrue(publicKeyBase64.length() > 100);
    }

    @Test
    void testKeyPairFromGenerated() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair keyPair = kpg.generateKeyPair();

        CryptoKeyPair cryptoKeyPair = new CryptoKeyPair(keyPair);
        KeyPair reconstructed = new KeyPair(cryptoKeyPair.getPublicKey(), cryptoKeyPair.getPrivateKey());
        assertNotNull(reconstructed);
        assertEquals(keyPair.getPublic(), reconstructed.getPublic());
        assertEquals(keyPair.getPrivate(), reconstructed.getPrivate());
    }
}