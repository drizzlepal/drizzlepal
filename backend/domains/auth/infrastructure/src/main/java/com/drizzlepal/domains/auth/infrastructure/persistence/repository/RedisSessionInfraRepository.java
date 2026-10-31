package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.SessionInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.config.AuthPropertiesInfraConfig;
import com.drizzlepal.domains.auth.infrastructure.config.ProviderInfraConfig;
import com.drizzlepal.domains.auth.infrastructure.exception.RedisAccessInfraException;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionInfraDataObj;

@Repository
@ConditionalOnProperty(name = "drizzlepal.auth.tokenStore.provider", havingValue = "REDIS", matchIfMissing = false)
public class RedisSessionInfraRepository implements SessionRepositoryDomainRepository, InfrastructureRepository {

    private final StringRedisTemplate stringRedisTemplate;

    private final ObjectMapper objectMapper;

    private final AuthPropertiesInfraConfig authProperties;

    /**
     * 构造 Redis 会话仓储实现。
     *
     * @param stringRedisTemplate
     *        Redis 字符串模板
     * @param objectMapper
     *        JSON 对象映射器
     * @param authProperties
     *        认证配置
     */
    public RedisSessionInfraRepository(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper,
            AuthPropertiesInfraConfig authProperties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.authProperties = authProperties;
    }

    @Override
    public SessionDomainAggregate save(SessionDomainAggregate session) {
        SessionInfraDataObj sessionDO = SessionInfraAssembler.toDO(session);
        SessionInfraDataObj existed = readSession(new SessionIdDomainValueObj(sessionDO.getId())).orElse(null);
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            sessionDO.setCreatedAt(now);
        } else {
            sessionDO.setCreatedAt(existed.getCreatedAt());
        }
        sessionDO.setUpdatedAt(now);
        writeSession(sessionDO);
        stringRedisTemplate.opsForSet().add(userSessionsKey(new UserIdDomainValueObj(sessionDO.getUserId())),
                sessionDO.getId());
        return session;
    }

    @Override
    public Optional<SessionDomainAggregate> findById(SessionIdDomainValueObj sessionId) {
        return readSession(sessionId).map(SessionInfraAssembler::toDomain);
    }

    @Override
    public Optional<SessionDomainAggregate> findActiveById(SessionIdDomainValueObj sessionId) {
        return readSession(sessionId).map(SessionInfraAssembler::toDomain).filter(this::isActive);
    }

    @Override
    public List<SessionDomainAggregate> findActiveByUserId(UserIdDomainValueObj userId) {
        List<String> sessionIds = new ArrayList<>();
        Optional.ofNullable(stringRedisTemplate.opsForSet().members(userSessionsKey(userId)))
                .ifPresent(sessionIds::addAll);
        List<SessionDomainAggregate> sessions = new ArrayList<>();
        for (String sessionId : sessionIds) {
            findById(new SessionIdDomainValueObj(sessionId)).filter(this::isActive).ifPresent(sessions::add);
        }
        return sessions;
    }

    @Override
    public void revokeById(SessionIdDomainValueObj sessionId) {
        findById(sessionId).ifPresent(session -> {
            session.revoke();
            save(session);
        });
    }

    @Override
    public void revokeByUserId(UserIdDomainValueObj userId) {
        findActiveByUserId(userId).forEach(session -> {
            session.revoke();
            save(session);
        });
    }

    private Optional<SessionInfraDataObj> readSession(SessionIdDomainValueObj sessionId) {
        String value = stringRedisTemplate.opsForValue().get(sessionKey(sessionId));
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(value, SessionInfraDataObj.class));
        } catch (IOException e) {
            throw new RedisAccessInfraException("读取 Redis 会话失败", e);
        }
    }

    private void writeSession(SessionInfraDataObj sessionDO) {
        try {
            String value = objectMapper.writeValueAsString(sessionDO);
            Duration ttl = Duration.between(LocalDateTime.now(), sessionDO.getExpiresAt());
            if (ttl.isNegative() || ttl.isZero()) {
                stringRedisTemplate.delete(sessionKey(new SessionIdDomainValueObj(sessionDO.getId())));
                return;
            }
            stringRedisTemplate.opsForValue().set(sessionKey(new SessionIdDomainValueObj(sessionDO.getId())), value,
                    ttl);
        } catch (JsonProcessingException e) {
            throw new RedisAccessInfraException("写入 Redis 会话失败", e);
        }
    }

    private boolean isActive(SessionDomainAggregate session) {
        return session.getStatus() == SessionStatusDomainValueObj.ACTIVE && session.getRevokedAt() == null
                && session.getExpiresAt().isAfter(LocalDateTime.now());
    }

    private String sessionKey(SessionIdDomainValueObj sessionId) {
        return authProperties.getTokenStore().getSessionKeyPrefix() + sessionId.getValue();
    }

    private String userSessionsKey(UserIdDomainValueObj userId) {
        return authProperties.getTokenStore().getUserSessionSetPrefix() + userId.getValue();
    }
}
