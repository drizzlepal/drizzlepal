package com.drizzlepal.commons.security;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

class TokenContextProviderTest {

    private JwtTokenCodec codec;

    @BeforeEach
    void setUp() {
        codec = new JwtTokenCodec(new ObjectMapper(), "test-secret-key-for-hmac-sha256");
        TokenContext.clear();
    }

    @AfterEach
    void tearDown() {
        TokenContext.clear();
    }

    @Test
    void get_shouldLazyDecodeTokenFromHeader() {
        AccessToken expected = validToken();
        String header = "Bearer " + codec.issue(expected);
        TokenContextProvider provider = new TokenContextProvider(() -> header, codec);

        AccessToken result = provider.get().orElseGet(() -> null);

        TestIo.input("authorizationHeader", header);
        TestIo.output("userId", result == null ? null : result.getUserId());
        assertNotNull(result);
        assertEquals(expected.getUserId(), result.getUserId());
        assertEquals(expected.getSessionId(), result.getSessionId());
        assertEquals(expected.getUsername(), result.getUsername());
    }

    @Test
    void get_shouldCachePayloadWithinThread() {
        AccessToken expected = validToken();
        String header = "Bearer " + codec.issue(expected);
        AtomicInteger decodeCount = new AtomicInteger();
        TokenCodec countingCodec = new TokenCodec() {
            @Override
            public String issue(AccessToken token) {
                return codec.issue(token);
            }

            @Override
            public AccessToken decode(String token) {
                decodeCount.incrementAndGet();
                return codec.decode(token);
            }
        };
        TokenContextProvider provider = new TokenContextProvider(() -> header, countingCodec);

        provider.get();
        provider.get();

        TestIo.input("authorizationHeader", header);
        TestIo.output("decodeCount", decodeCount.get());
        assertEquals(1, decodeCount.get());
    }

    @Test
    void get_shouldReturnEmptyWhenNoToken() {
        TokenContextProvider provider = new TokenContextProvider(() -> null, codec);

        TestIo.input("authorizationHeader", null);
        TestIo.output("present", provider.get().isPresent());
        assertTrue(provider.get().isEmpty());
    }

    @Test
    void get_shouldReturnEmptyWhenTokenInvalid() {
        TokenContextProvider provider = new TokenContextProvider(() -> "Bearer invalid-token", codec);

        TestIo.input("authorizationHeader", "Bearer invalid-token");
        TestIo.output("present", provider.get().isPresent());
        assertTrue(provider.get().isEmpty());
    }

    @Test
    void get_shouldPreferCachedContextWithoutTouchingSource() {
        AccessToken cached = validToken();
        TokenContext.put(cached);
        TokenContextProvider provider = new TokenContextProvider(() -> null, codec);

        AccessToken result = provider.get().orElseGet(() -> null);

        TestIo.input("cachedToken", cached);
        TestIo.output("userId", result == null ? null : result.getUserId());
        assertNotNull(result);
        assertEquals(cached.getUserId(), result.getUserId());
    }

    @Test
    void getUserId_shouldMapFromPayload() {
        AccessToken expected = validToken();
        TokenContextProvider provider = new TokenContextProvider(() -> "Bearer " + codec.issue(expected), codec);

        String userId = provider.getUserId().orElseGet(() -> null);

        TestIo.input("expectedUserId", expected.getUserId());
        TestIo.output("userId", userId);
        assertEquals(expected.getUserId(), userId);
    }

    private AccessToken validToken() {
        LocalDateTime now = LocalDateTime.now();
        return new AccessToken("operator-1", "session-1", "tester", now.minusMinutes(1), now.plusHours(1));
    }

}
