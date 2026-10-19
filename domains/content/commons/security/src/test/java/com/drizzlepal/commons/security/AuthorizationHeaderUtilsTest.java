package com.drizzlepal.commons.security;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuthorizationHeaderUtilsTest {

    @Test
    void extractBearerToken_shouldReturnToken() {
        String token = AuthorizationHeaderUtils.extractBearerToken("Bearer abc123");
        TestIo.input("authorization", "Bearer abc123");
        TestIo.output("token", token);
        assertEquals("abc123", token);
    }

    @Test
    void extractBearerToken_shouldReturnNullForInvalidHeader() {
        String token = AuthorizationHeaderUtils.extractBearerToken("Basic abc123");
        TestIo.input("authorization", "Basic abc123");
        TestIo.output("token", token);
        assertNull(token);
    }

}
