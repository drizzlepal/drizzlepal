package com.drizzlepal.commons.security.spring;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TokenPropertiesTest {

    @Test
    void defaultTokenSecretShouldBeChangeMe() {
        TokenProperties properties = new TokenProperties();
        TestIo.output("tokenSecret", properties.getTokenSecret());
        assertEquals("change-me-auth-access-token-secret", properties.getTokenSecret());
    }

    @Test
    void tokenSecretShouldBeSettableAndGettable() {
        TokenProperties properties = new TokenProperties();
        properties.setTokenSecret("custom-secret-key-12345");
        TestIo.output("tokenSecret", properties.getTokenSecret());
        assertEquals("custom-secret-key-12345", properties.getTokenSecret());
    }

}
