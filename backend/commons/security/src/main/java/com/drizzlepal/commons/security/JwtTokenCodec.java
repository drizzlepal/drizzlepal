package com.drizzlepal.commons.security;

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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 基于 HS256 的 JWT 访问令牌编解码实现，载荷包含 sub/sid/uname/iat/exp 字段。
 */
public class JwtTokenCodec implements TokenCodec {

    /**
     * JWT 签名算法名称。
     */
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    /**
     * JWT 载荷 JSON 对象映射器，用于载荷的序列化与反序列化。
     */
    private final ObjectMapper objectMapper;

    /**
     * JWT 签名与验证密钥。
     */
    private final String tokenSecret;

    /**
     * 构造基于 HS256 的 JWT 访问令牌编解码实现。
     *
     * @param objectMapper JSON 对象映射器
     * @param tokenSecret  签名与验证密钥
     */
    public JwtTokenCodec(ObjectMapper objectMapper, String tokenSecret) {
        this.objectMapper = objectMapper;
        this.tokenSecret = tokenSecret;
    }

    @Override
    public String issue(AccessToken token) {
        try {
            String header = encodeJson(Map.of("alg", "HS256", "typ", "JWT"));
            String body = encodeJson(buildPayload(token));
            String content = header + "." + body;
            return content + "." + sign(content);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("生成访问令牌失败", e);
        }
    }

    @Override
    public AccessToken decode(String token) {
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
            AccessToken accessToken = mapPayload(payload);
            if (!accessToken.getExpiresAt().isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
                throw new IllegalArgumentException("访问令牌已过期");
            }
            return accessToken;
        } catch (IOException e) {
            throw new IllegalStateException("解析访问令牌失败", e);
        }
    }

    private Map<String, Object> buildPayload(AccessToken token) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", token.getUserId());
        payload.put("sid", token.getSessionId());
        payload.put("uname", token.getUsername());
        payload.put("iat", token.getIssuedAt().toEpochSecond(ZoneOffset.UTC));
        payload.put("exp", token.getExpiresAt().toEpochSecond(ZoneOffset.UTC));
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

    private AccessToken mapPayload(Map<String, Object> payload) {
        String userId = String.valueOf(payload.get("sub"));
        String sessionId = String.valueOf(payload.get("sid"));
        String username = String.valueOf(payload.get("uname"));
        LocalDateTime issuedAt = LocalDateTime
                .ofInstant(Instant.ofEpochSecond(((Number) payload.get("iat")).longValue()), ZoneOffset.UTC);
        LocalDateTime expiresAt = LocalDateTime
                .ofInstant(Instant.ofEpochSecond(((Number) payload.get("exp")).longValue()), ZoneOffset.UTC);
        return new AccessToken(userId, sessionId, username, issuedAt, expiresAt);
    }

    private String sign(String content) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec secretKeySpec = new SecretKeySpec(tokenSecret.getBytes(StandardCharsets.UTF_8),
                    HMAC_ALGORITHM);
            mac.init(secretKeySpec);
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("生成访问令牌签名失败", e);
        }
    }

}
