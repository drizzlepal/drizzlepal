package com.drizzlepal.commons.security;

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

import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

class JwtTokenCodecTest {

    private static final String SECRET = "test-secret-key-for-hmac-sha256";

    private ObjectMapper objectMapper;

    private JwtTokenCodec codec;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        codec = new JwtTokenCodec(objectMapper, SECRET);
    }

    @Test
    void issue_shouldReturnThreePartToken() {
        AccessToken token = new AccessToken("user-1", "session-1", "testuser",
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), LocalDateTime.now(ZoneOffset.UTC).plusHours(48));

        String issued = codec.issue(token);

        TestIo.input("token", token);
        TestIo.output("issuedToken", issued);
        assertNotNull(issued);
        String[] parts = issued.split("\\.");
        assertEquals(3, parts.length);
        assertFalse(parts[0].isEmpty());
        assertFalse(parts[1].isEmpty());
        assertFalse(parts[2].isEmpty());
    }

    @Test
    void decode_shouldReturnTokenWhenSignatureIsValid() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AccessToken token = new AccessToken("user-1", "session-1", "testuser", now.minusMinutes(1), now.plusHours(48));

        String issued = codec.issue(token);
        AccessToken decoded = codec.decode(issued);

        TestIo.input("issuedToken", issued);
        TestIo.output("decoded", decoded);
        assertEquals(token.getUserId(), decoded.getUserId());
        assertEquals(token.getSessionId(), decoded.getSessionId());
        assertEquals(token.getUsername(), decoded.getUsername());
    }

    @Test
    void decode_shouldRejectExpiredToken() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AccessToken token = new AccessToken("user-1", "session-1", "testuser", now.minusHours(2), now.minusHours(1));

        String issued = codec.issue(token);

        TestIo.input("issuedToken", issued);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> codec.decode(issued));
    }

    @Test
    void decode_shouldRejectTamperedToken() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AccessToken token = new AccessToken("user-1", "session-1", "testuser", now.minusMinutes(1), now.plusHours(48));

        String issued = codec.issue(token);
        String[] parts = issued.split("\\.");
        String tampered = parts[0] + "." + "injected" + "." + parts[2];

        TestIo.input("tamperedToken", tampered);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> codec.decode(tampered));
    }

    @Test
    void decode_shouldRejectTokenWithInvalidSignature() throws Exception {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AccessToken token = new AccessToken("user-1", "session-1", "testuser", now.minusMinutes(1), now.plusHours(48));

        String header = base64UrlEncode(Map.of("alg", "HS256", "typ", "JWT"));
        String body = base64UrlEncode(Map.of("sub", token.getUserId(), "sid", token.getSessionId(), "uname",
                token.getUsername(), "iat", token.getIssuedAt().toEpochSecond(ZoneOffset.UTC), "exp",
                token.getExpiresAt().toEpochSecond(ZoneOffset.UTC)));
        String content = header + "." + body;
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec key = new SecretKeySpec("wrong-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(key);
        String signature = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        String forgedToken = content + "." + signature;

        TestIo.input("forgedToken", forgedToken);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> codec.decode(forgedToken));
    }

    @Test
    void decode_shouldRejectMalformedToken() {
        TestIo.input("invalidToken", "invalid-token");
        TestIo.input("twoPartToken", "part1.part2");
        TestIo.input("emptyToken", "");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> codec.decode("invalid-token"));
        assertThrows(IllegalArgumentException.class, () -> codec.decode("part1.part2"));
        assertThrows(IllegalArgumentException.class, () -> codec.decode(""));
    }

    private String base64UrlEncode(Map<String, Object> value) throws JsonProcessingException {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(objectMapper.writeValueAsBytes(value));
    }

}
