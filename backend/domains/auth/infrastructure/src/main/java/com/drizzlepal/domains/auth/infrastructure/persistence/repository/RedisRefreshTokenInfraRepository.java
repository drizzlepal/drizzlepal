package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.RefreshTokenInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.config.AuthPropertiesInfraConfig;
import com.drizzlepal.domains.auth.infrastructure.exception.RedisAccessInfraException;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenInfraDataObj;

@Repository
@ConditionalOnProperty(name = "drizzlepal.auth.tokenStore.provider", havingValue = "REDIS", matchIfMissing = false)
public class RedisRefreshTokenInfraRepository
        implements RefreshTokenRepositoryDomainRepository, InfrastructureRepository {

    /** Redis 字符串模板。 */
    private final StringRedisTemplate stringRedisTemplate;

    /** JSON 对象映射器。 */
    private final ObjectMapper objectMapper;

    /** 认证配置。 */
    private final AuthPropertiesInfraConfig authProperties;

    /**
     * 构造 Redis 刷新令牌仓储实现。
     *
     * @param stringRedisTemplate Redis 字符串模板
     * @param objectMapper        JSON 对象映射器
     * @param authProperties      认证配置
     */
    public RedisRefreshTokenInfraRepository(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper,
            AuthPropertiesInfraConfig authProperties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.authProperties = authProperties;
    }

    @Override
    public RefreshTokenDomainAggregate save(RefreshTokenDomainAggregate refreshToken) {
        RefreshTokenInfraDataObj refreshTokenDO = RefreshTokenInfraAssembler.toDO(refreshToken);
        RefreshTokenInfraDataObj existed = readRefreshToken(new RefreshTokenIdDomainValueObj(refreshTokenDO.getId()))
                .orElseGet(() -> null);
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            refreshTokenDO.setCreatedAt(now);
        } else {
            refreshTokenDO.setCreatedAt(existed.getCreatedAt());
        }
        Duration remaining = ttl(refreshTokenDO.getExpiresAt());
        if (remaining.isZero()) {
            stringRedisTemplate.delete(refreshTokenKey(new RefreshTokenIdDomainValueObj(refreshTokenDO.getId())));
            stringRedisTemplate.delete(refreshTokenHashKey(refreshTokenDO.getTokenHash()));
            stringRedisTemplate.opsForSet().remove(
                    refreshTokenSessionKey(new SessionIdDomainValueObj(refreshTokenDO.getSessionId())),
                    refreshTokenDO.getId());
            return refreshToken;
        }
        writeRefreshToken(refreshTokenDO);
        stringRedisTemplate.opsForValue().set(refreshTokenHashKey(refreshTokenDO.getTokenHash()),
                refreshTokenDO.getId(), remaining);
        stringRedisTemplate.opsForSet().add(
                refreshTokenSessionKey(new SessionIdDomainValueObj(refreshTokenDO.getSessionId())),
                refreshTokenDO.getId());
        return refreshToken;
    }

    @Override
    public Optional<RefreshTokenDomainAggregate> findById(RefreshTokenIdDomainValueObj refreshTokenId) {
        return readRefreshToken(refreshTokenId).map(RefreshTokenInfraAssembler::toDomain);
    }

    @Override
    public Optional<RefreshTokenDomainAggregate> findActiveByTokenHash(String tokenHash) {
        String refreshTokenId = stringRedisTemplate.opsForValue().get(refreshTokenHashKey(tokenHash));
        if (refreshTokenId == null || refreshTokenId.isBlank()) {
            return Optional.empty();
        }
        return findById(new RefreshTokenIdDomainValueObj(refreshTokenId)).filter(this::isActive);
    }

    @Override
    public Optional<RefreshTokenDomainAggregate> findByTokenHashIncludeRevoked(String tokenHash) {
        String refreshTokenId = stringRedisTemplate.opsForValue().get(refreshTokenHashKey(tokenHash));
        if (refreshTokenId == null || refreshTokenId.isBlank()) {
            return Optional.empty();
        }
        return findById(new RefreshTokenIdDomainValueObj(refreshTokenId))
                .filter(token -> token.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    @Override
    public Optional<RefreshTokenDomainAggregate> findActiveBySessionId(SessionIdDomainValueObj sessionId) {
        List<RefreshTokenDomainAggregate> tokens = loadBySessionId(sessionId);
        return tokens.stream().filter(this::isActive)
                .max(Comparator.comparing(RefreshTokenDomainAggregate::getExpiresAt));
    }

    @Override
    public void revokeById(RefreshTokenIdDomainValueObj refreshTokenId) {
        readRefreshToken(refreshTokenId).ifPresent(refreshTokenDO -> {
            refreshTokenDO.setRevokedAt(LocalDateTime.now());
            writeRefreshToken(refreshTokenDO);
        });
    }

    @Override
    public void revokeBySessionId(SessionIdDomainValueObj sessionId) {
        for (RefreshTokenDomainAggregate refreshToken : loadBySessionId(sessionId)) {
            revokeById(refreshToken.getId());
        }
    }

    private List<RefreshTokenDomainAggregate> loadBySessionId(SessionIdDomainValueObj sessionId) {
        List<String> refreshTokenIds = new ArrayList<>();
        Optional.ofNullable(stringRedisTemplate.opsForSet().members(refreshTokenSessionKey(sessionId)))
                .ifPresent(refreshTokenIds::addAll);
        List<RefreshTokenDomainAggregate> tokens = new ArrayList<>();
        for (String refreshTokenId : refreshTokenIds) {
            findById(new RefreshTokenIdDomainValueObj(refreshTokenId)).ifPresent(tokens::add);
        }
        return tokens;
    }

    private Optional<RefreshTokenInfraDataObj> readRefreshToken(RefreshTokenIdDomainValueObj refreshTokenId) {
        String value = stringRedisTemplate.opsForValue().get(refreshTokenKey(refreshTokenId));
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(value, RefreshTokenInfraDataObj.class));
        } catch (IOException e) {
            throw new RedisAccessInfraException("读取 Redis 刷新令牌失败", e);
        }
    }

    private void writeRefreshToken(RefreshTokenInfraDataObj refreshTokenDO) {
        try {
            String value = objectMapper.writeValueAsString(refreshTokenDO);
            Duration ttl = ttl(refreshTokenDO.getExpiresAt());
            if (ttl.isNegative() || ttl.isZero()) {
                stringRedisTemplate.delete(refreshTokenKey(new RefreshTokenIdDomainValueObj(refreshTokenDO.getId())));
                return;
            }
            stringRedisTemplate.opsForValue()
                    .set(refreshTokenKey(new RefreshTokenIdDomainValueObj(refreshTokenDO.getId())), value, ttl);
        } catch (JsonProcessingException e) {
            throw new RedisAccessInfraException("写入 Redis 刷新令牌失败", e);
        }
    }

    private boolean isActive(RefreshTokenDomainAggregate refreshToken) {
        return refreshToken.getRevokedAt() == null && refreshToken.getExpiresAt().isAfter(LocalDateTime.now());
    }

    private static Duration ttl(LocalDateTime expiresAt) {
        Duration ttl = Duration.between(LocalDateTime.now(), expiresAt);
        return ttl.isNegative() ? Duration.ZERO : ttl;
    }

    private String refreshTokenKey(RefreshTokenIdDomainValueObj refreshTokenId) {
        return authProperties.getTokenStore().getRefreshTokenKeyPrefix() + refreshTokenId.getValue();
    }

    private String refreshTokenHashKey(String tokenHash) {
        return authProperties.getTokenStore().getRefreshTokenHashPrefix() + tokenHash;
    }

    private String refreshTokenSessionKey(SessionIdDomainValueObj sessionId) {
        return authProperties.getTokenStore().getRefreshTokenSessionSetPrefix() + sessionId.getValue();
    }
}
