package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.auth.application.model.RefreshToken;
import com.drizzlepal.domains.auth.application.model.RefreshTokenId;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.application.repository.RefreshTokenRepository;
import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties;
import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties.TokenStore.Provider;
import com.drizzlepal.domains.auth.infrastructure.config.condition.ConditionalOnAuthTokenStoreProvider;
import com.drizzlepal.domains.auth.infrastructure.exception.RedisAccessException;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.RefreshTokenAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenDO;

@Repository
@ConditionalOnAuthTokenStoreProvider(Provider.REDIS)
public class RedisRefreshTokenRepositoryImpl implements RefreshTokenRepository {

    private final StringRedisTemplate stringRedisTemplate;

    private final ObjectMapper objectMapper;

    private final AuthProperties authProperties;

    /**
     * 构造 Redis 刷新令牌仓储实现。
     *
     * @param stringRedisTemplate
     *        Redis 字符串模板
     * @param objectMapper
     *        JSON 对象映射器
     * @param authProperties
     *        认证配置
     */
    public RedisRefreshTokenRepositoryImpl(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper,
            AuthProperties authProperties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.authProperties = authProperties;
    }

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
        RefreshTokenDO refreshTokenDO = RefreshTokenAssembler.toDO(refreshToken);
        RefreshTokenDO existed = readRefreshToken(new RefreshTokenId(refreshTokenDO.getId())).orElse(null);
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            refreshTokenDO.setCreatedAt(now);
        } else {
            refreshTokenDO.setCreatedAt(existed.getCreatedAt());
        }
        Duration remaining = ttl(refreshTokenDO.getExpiresAt());
        if (remaining.isZero()) {
            stringRedisTemplate.delete(refreshTokenKey(new RefreshTokenId(refreshTokenDO.getId())));
            stringRedisTemplate.delete(refreshTokenHashKey(refreshTokenDO.getTokenHash()));
            stringRedisTemplate.opsForSet().remove(refreshTokenSessionKey(new SessionId(refreshTokenDO.getSessionId())),
                    refreshTokenDO.getId());
            return refreshToken;
        }
        writeRefreshToken(refreshTokenDO);
        stringRedisTemplate.opsForValue().set(refreshTokenHashKey(refreshTokenDO.getTokenHash()),
                refreshTokenDO.getId(), remaining);
        stringRedisTemplate.opsForSet().add(refreshTokenSessionKey(new SessionId(refreshTokenDO.getSessionId())),
                refreshTokenDO.getId());
        return refreshToken;
    }

    @Override
    public Optional<RefreshToken> findById(RefreshTokenId refreshTokenId) {
        return readRefreshToken(refreshTokenId).map(RefreshTokenAssembler::toDomain);
    }

    @Override
    public Optional<RefreshToken> findActiveByTokenHash(String tokenHash) {
        String refreshTokenId = stringRedisTemplate.opsForValue().get(refreshTokenHashKey(tokenHash));
        if (refreshTokenId == null || refreshTokenId.isBlank()) {
            return Optional.empty();
        }
        return findById(new RefreshTokenId(refreshTokenId)).filter(this::isActive);
    }

    @Override
    public Optional<RefreshToken> findActiveBySessionId(SessionId sessionId) {
        List<RefreshToken> tokens = loadBySessionId(sessionId);
        return tokens.stream().filter(this::isActive).max(Comparator.comparing(RefreshToken::getExpiresAt));
    }

    @Override
    public void revokeById(RefreshTokenId refreshTokenId) {
        readRefreshToken(refreshTokenId).ifPresent(refreshTokenDO -> {
            refreshTokenDO.setRevokedAt(LocalDateTime.now());
            writeRefreshToken(refreshTokenDO);
        });
    }

    @Override
    public void revokeBySessionId(SessionId sessionId) {
        for (RefreshToken refreshToken : loadBySessionId(sessionId)) {
            revokeById(refreshToken.getId());
        }
    }

    private List<RefreshToken> loadBySessionId(SessionId sessionId) {
        List<String> refreshTokenIds = new ArrayList<>();
        Optional.ofNullable(stringRedisTemplate.opsForSet().members(refreshTokenSessionKey(sessionId)))
                .ifPresent(refreshTokenIds::addAll);
        List<RefreshToken> tokens = new ArrayList<>();
        for (String refreshTokenId : refreshTokenIds) {
            findById(new RefreshTokenId(refreshTokenId)).ifPresent(tokens::add);
        }
        return tokens;
    }

    private Optional<RefreshTokenDO> readRefreshToken(RefreshTokenId refreshTokenId) {
        String value = stringRedisTemplate.opsForValue().get(refreshTokenKey(refreshTokenId));
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(value, RefreshTokenDO.class));
        } catch (IOException e) {
            throw new RedisAccessException("读取 Redis 刷新令牌失败", e);
        }
    }

    private void writeRefreshToken(RefreshTokenDO refreshTokenDO) {
        try {
            String value = objectMapper.writeValueAsString(refreshTokenDO);
            Duration ttl = ttl(refreshTokenDO.getExpiresAt());
            if (ttl.isNegative() || ttl.isZero()) {
                stringRedisTemplate.delete(refreshTokenKey(new RefreshTokenId(refreshTokenDO.getId())));
                return;
            }
            stringRedisTemplate.opsForValue().set(refreshTokenKey(new RefreshTokenId(refreshTokenDO.getId())), value,
                    ttl);
        } catch (JsonProcessingException e) {
            throw new RedisAccessException("写入 Redis 刷新令牌失败", e);
        }
    }

    private boolean isActive(RefreshToken refreshToken) {
        return refreshToken.getRevokedAt() == null && refreshToken.getExpiresAt().isAfter(LocalDateTime.now());
    }

    private static Duration ttl(LocalDateTime expiresAt) {
        Duration ttl = Duration.between(LocalDateTime.now(), expiresAt);
        return ttl.isNegative() ? Duration.ZERO : ttl;
    }

    private String refreshTokenKey(RefreshTokenId refreshTokenId) {
        return authProperties.getTokenStore().getRefreshTokenKeyPrefix() + refreshTokenId.getValue();
    }

    private String refreshTokenHashKey(String tokenHash) {
        return authProperties.getTokenStore().getRefreshTokenHashPrefix() + tokenHash;
    }

    private String refreshTokenSessionKey(SessionId sessionId) {
        return authProperties.getTokenStore().getRefreshTokenSessionSetPrefix() + sessionId.getValue();
    }
}
