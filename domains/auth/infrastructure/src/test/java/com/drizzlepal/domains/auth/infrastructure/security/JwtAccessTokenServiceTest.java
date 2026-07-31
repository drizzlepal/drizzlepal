package com.drizzlepal.domains.auth.infrastructure.security;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.domains.auth.application.model.AccessTokenPayload;
import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

class JwtAccessTokenServiceTest {

    private static final String SECRET = "test-secret-key-for-hmac-sha256";

    private ObjectMapper objectMapper;

    private AuthProperties authProperties;

    private JwtAccessTokenService service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        authProperties = new AuthProperties();
        authProperties.getToken().setAccessTokenSecret(SECRET);
        service = new JwtAccessTokenService(objectMapper, authProperties);
    }

    @Test
    void issue_shouldReturnThreePartToken() {
        AccessTokenPayload payload = new AccessTokenPayload("user-1", "session-1", "testuser",
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), LocalDateTime.now(ZoneOffset.UTC).plusHours(48));

        String token = service.issue(payload);

        TestIo.input("payload", payload);
        TestIo.output("token", token);
        assertNotNull(token);
        String[] parts = token.split("\\.");
        assertEquals(3, parts.length);
        assertFalse(parts[0].isEmpty());
        assertFalse(parts[1].isEmpty());
        assertFalse(parts[2].isEmpty());
    }

    @Test
    void decode_shouldReturnPayloadWhenSignatureIsValid() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AccessTokenPayload payload = new AccessTokenPayload("user-1", "session-1", "testuser", now.minusMinutes(1),
                now.plusHours(48));

        String token = service.issue(payload);
        AccessTokenPayload decoded = service.decode(token);

        TestIo.input("token", token);
        TestIo.output("decoded", decoded);
        assertEquals(payload.getUserId(), decoded.getUserId());
        assertEquals(payload.getSessionId(), decoded.getSessionId());
        assertEquals(payload.getUsername(), decoded.getUsername());
    }

    @Test
    void decode_shouldRejectExpiredToken() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AccessTokenPayload payload = new AccessTokenPayload("user-1", "session-1", "testuser", now.minusHours(2),
                now.minusHours(1));

        String token = service.issue(payload);

        TestIo.input("token", token);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> service.decode(token));
    }

    @Test
    void decode_shouldRejectTamperedToken() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AccessTokenPayload payload = new AccessTokenPayload("user-1", "session-1", "testuser", now.minusMinutes(1),
                now.plusHours(48));

        String token = service.issue(payload);
        String[] parts = token.split("\\.");
        String tampered = parts[0] + "." + "injected" + "." + parts[2];

        TestIo.input("tamperedToken", tampered);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> service.decode(tampered));
    }

    @Test
    void decode_shouldRejectTokenWithInvalidSignature() throws Exception {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AccessTokenPayload payload = new AccessTokenPayload("user-1", "session-1", "testuser", now.minusMinutes(1),
                now.plusHours(48));

        String header = base64UrlEncode(Map.of("alg", "HS256", "typ", "JWT"));
        String body = base64UrlEncode(Map.of("sub", payload.getUserId(), "sid", payload.getSessionId(), "uname",
                payload.getUsername(), "iat", payload.getIssuedAt().toEpochSecond(ZoneOffset.UTC), "exp",
                payload.getExpiresAt().toEpochSecond(ZoneOffset.UTC)));
        String content = header + "." + body;
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec key = new SecretKeySpec("wrong-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(key);
        String signature = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        String forgedToken = content + "." + signature;

        TestIo.input("forgedToken", forgedToken);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> service.decode(forgedToken));
    }

    @Test
    void decode_shouldRejectMalformedToken() {
        TestIo.input("invalidToken", "invalid-token");
        TestIo.input("twoPartToken", "part1.part2");
        TestIo.input("emptyToken", "");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> service.decode("invalid-token"));
        assertThrows(IllegalArgumentException.class, () -> service.decode("part1.part2"));
        assertThrows(IllegalArgumentException.class, () -> service.decode(""));
    }

    private String base64UrlEncode(Map<String, Object> value) throws JsonProcessingException {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(objectMapper.writeValueAsBytes(value));
    }

}
