package com.drizzlepal.domains.auth.infrastructure.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.application.model.AccessTokenPayload;
import com.drizzlepal.domains.auth.application.port.AccessTokenCodec;
import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class JwtAccessTokenService implements AccessTokenCodec {

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final ObjectMapper objectMapper;

    private final AuthProperties authProperties;

    public JwtAccessTokenService(ObjectMapper objectMapper, AuthProperties authProperties) {
        this.objectMapper = objectMapper;
        this.authProperties = authProperties;
    }

    @Override
    public String issue(AccessTokenPayload payload) {
        try {
            String header = encodeJson(Map.of("alg", "HS256", "typ", "JWT"));
            String body = encodeJson(buildPayload(payload));
            String content = header + "." + body;
            return content + "." + sign(content);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("生成访问令牌失败", e);
        }
    }

    @Override
    public AccessTokenPayload decode(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                throw new IllegalArgumentException("访问令牌格式不正确");
            }
            String content = parts[0] + "." + parts[1];
            String expected = sign(content);
            if (!expected.equals(parts[2])) {
                throw new IllegalArgumentException("访问令牌签名无效");
            }
            Map<String, Object> payload = decodePayload(parts[1]);
            AccessTokenPayload accessTokenPayload = mapPayload(payload);
            if (!accessTokenPayload.getExpiresAt().isAfter(LocalDateTime.now())) {
                throw new IllegalArgumentException("访问令牌已过期");
            }
            return accessTokenPayload;
        } catch (IOException e) {
            throw new IllegalStateException("解析访问令牌失败", e);
        }
    }

    private Map<String, Object> buildPayload(AccessTokenPayload accessTokenPayload) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", accessTokenPayload.getUserId());
        payload.put("sid", accessTokenPayload.getSessionId());
        payload.put("uname", accessTokenPayload.getUsername());
        payload.put("iat", accessTokenPayload.getIssuedAt().toEpochSecond(ZoneOffset.UTC));
        payload.put("exp", accessTokenPayload.getExpiresAt().toEpochSecond(ZoneOffset.UTC));
        return payload;
    }

    private String encodeJson(Map<String, Object> value) throws JsonProcessingException {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(objectMapper.writeValueAsBytes(value));
    }

    private Map<String, Object> decodePayload(String payload) throws IOException {
        byte[] bytes = Base64.getUrlDecoder().decode(payload);
        return objectMapper.readValue(bytes, new TypeReference<Map<String, Object>>() {
        });
    }

    private AccessTokenPayload mapPayload(Map<String, Object> payload) {
        String userId = String.valueOf(payload.get("sub"));
        String sessionId = String.valueOf(payload.get("sid"));
        String username = String.valueOf(payload.get("uname"));
        LocalDateTime issuedAt = LocalDateTime
                .ofInstant(Instant.ofEpochSecond(((Number) payload.get("iat")).longValue()), ZoneOffset.UTC);
        LocalDateTime expiresAt = LocalDateTime
                .ofInstant(Instant.ofEpochSecond(((Number) payload.get("exp")).longValue()), ZoneOffset.UTC);
        return new AccessTokenPayload(userId, sessionId, username, issuedAt, expiresAt);
    }

    private String sign(String content) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec secretKeySpec = new SecretKeySpec(
                    authProperties.getToken().getAccessTokenSecret().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
            mac.init(secretKeySpec);
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("生成访问令牌签名失败", e);
        }
    }

}
