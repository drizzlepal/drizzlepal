package com.drizzlepal.commons.security.crypto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@link PublicKeyResponse} 单元测试。
 */
class PublicKeyResponseTest {

    @Test
    void shouldExposeDefaultsWhenNoPublicKeyGiven() {
        PublicKeyResponse response = new PublicKeyResponse();

        assertNull(response.getPublicKey());
        assertEquals("RSA-OAEP-256", response.getAlgorithm());
        assertEquals("SPKI", response.getKeyFormat());
    }

    @Test
    void shouldCarryPublicKeyFromConstructor() {
        PublicKeyResponse response = new PublicKeyResponse("MIIBIjANBgkq");

        assertEquals("MIIBIjANBgkq", response.getPublicKey());
    }

    @Test
    void shouldAllowOverridingAllFields() {
        PublicKeyResponse response = new PublicKeyResponse();
        response.setPublicKey("PUB");
        response.setAlgorithm("RSA-OAEP-SHA1");
        response.setKeyFormat("DER");

        assertEquals("PUB", response.getPublicKey());
        assertEquals("RSA-OAEP-SHA1", response.getAlgorithm());
        assertEquals("DER", response.getKeyFormat());
    }
}
