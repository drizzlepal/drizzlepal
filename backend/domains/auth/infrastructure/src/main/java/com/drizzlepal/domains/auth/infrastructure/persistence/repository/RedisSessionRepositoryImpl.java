package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.SessionAssembler;
import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties;
import com.drizzlepal.domains.auth.infrastructure.config.ConditionalOnAuthTokenStoreProvider;
import com.drizzlepal.domains.auth.infrastructure.config.ProviderDomainAggregate;
import com.drizzlepal.domains.auth.infrastructure.exception.RedisAccessException;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionDO;

@Repository
@ConditionalOnAuthTokenStoreProvider(ProviderDomainAggregate.REDIS)
public class RedisSessionRepositoryImpl implements SessionRepositoryDomainRepository {

    private final StringRedisTemplate stringRedisTemplate;

    private final ObjectMapper objectMapper;

    private final AuthProperties authProperties;

    /**
     * 构造 Redis 会话仓储实现。
     *
     * @param stringRedisTemplate Redis 字符串模板
     * @param objectMapper        JSON 对象映射器
     * @param authProperties      认证配置
     */
    public RedisSessionRepositoryImpl(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper,
            AuthProperties authProperties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.authProperties = authProperties;
    }

    @Override
    public SessionDomainAggregate save(SessionDomainAggregate session) {
        SessionDO sessionDO = SessionAssembler.toDO(session);
        SessionDO existed = readSession(new SessionIdDomainValueObj(sessionDO.getId())).orElse(null);
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            sessionDO.setCreatedAt(now);
        } else {
            sessionDO.setCreatedAt(existed.getCreatedAt());
        }
        sessionDO.setUpdatedAt(now);
        writeSession(sessionDO);
        stringRedisTemplate.opsForSet().add(userSessionsKey(new UserIdDomainValueObj(sessionDO.getUserId())), sessionDO.getId());
        return session;
    }

    @Override
    public Optional<SessionDomainAggregate> findById(SessionIdDomainValueObj sessionId) {
        return readSession(sessionId).map(SessionAssembler::toDomain);
    }

    @Override
    public Optional<SessionDomainAggregate> findActiveById(SessionIdDomainValueObj sessionId) {
        return readSession(sessionId).map(SessionAssembler::toDomain).filter(this::isActive);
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

    private Optional<SessionDO> readSession(SessionIdDomainValueObj sessionId) {
        String value = stringRedisTemplate.opsForValue().get(sessionKey(sessionId));
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(value, SessionDO.class));
        } catch (IOException e) {
            throw new RedisAccessException("读取 Redis 会话失败", e);
        }
    }

    private void writeSession(SessionDO sessionDO) {
        try {
            String value = objectMapper.writeValueAsString(sessionDO);
            Duration ttl = Duration.between(LocalDateTime.now(), sessionDO.getExpiresAt());
            if (ttl.isNegative() || ttl.isZero()) {
                stringRedisTemplate.delete(sessionKey(new SessionIdDomainValueObj(sessionDO.getId())));
                return;
            }
            stringRedisTemplate.opsForValue().set(sessionKey(new SessionIdDomainValueObj(sessionDO.getId())), value, ttl);
        } catch (JsonProcessingException e) {
            throw new RedisAccessException("写入 Redis 会话失败", e);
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
