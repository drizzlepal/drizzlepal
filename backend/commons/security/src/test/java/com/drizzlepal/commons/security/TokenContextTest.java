package com.drizzlepal.commons.security;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TokenContextTest {

    @Test
    void getShouldReturnNullWhenNotSet() {
        TokenContext.clear();
        TestIo.output("result", TokenContext.get());
        assertNull(TokenContext.get());
    }

    @Test
    void putAndGetShouldRoundTrip() {
        AccessToken token = new AccessToken("u1", "s1", "testuser",
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), LocalDateTime.now(ZoneOffset.UTC).plusHours(1));
        TestIo.input("token", token);
        TokenContext.put(token);
        TestIo.output("result", TokenContext.get());
        assertEquals(token, TokenContext.get());
    }

    @Test
    void putNullShouldBeEquivalentToClear() {
        TokenContext.clear();
        TokenContext.put(null);
        TestIo.output("resultAfter", TokenContext.get());
        assertNull(TokenContext.get());
    }

    @Test
    void clearShouldRemoveToken() {
        AccessToken token = new AccessToken("u1", "s1", "testuser",
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), LocalDateTime.now(ZoneOffset.UTC).plusHours(1));
        TokenContext.put(token);
        TokenContext.clear();
        TestIo.output("result", TokenContext.get());
        assertNull(TokenContext.get());
    }

    @Test
    void withTokenShouldExecuteAndRestorePrevious() {
        AccessToken previous = new AccessToken("prev", "s1", "prevuser",
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), LocalDateTime.now(ZoneOffset.UTC).plusHours(1));
        AccessToken temp = new AccessToken("temp", "s2", "tempuser",
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), LocalDateTime.now(ZoneOffset.UTC).plusHours(1));
        TokenContext.put(previous);

        String result = TokenContext.withToken(temp, () -> {
            TestIo.output("inside", TokenContext.get().getUserId());
            return TokenContext.get().getUserId();
        });

        TestIo.output("result", result);
        TestIo.output("restored", TokenContext.get().getUserId());
        assertEquals("temp", result);
        assertEquals("prev", TokenContext.get().getUserId());
    }

    @Test
    void withTokenShouldClearWhenPreviousIsNull() {
        TokenContext.clear();
        AccessToken temp = new AccessToken("temp", "s2", "tempuser",
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), LocalDateTime.now(ZoneOffset.UTC).plusHours(1));

        TokenContext.withToken(temp, () -> TokenContext.get().getUserId());

        TestIo.output("result", TokenContext.get());
        assertNull(TokenContext.get());
    }

}
