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
import com.drizzlepal.domains.auth.application.model.Session;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.application.model.SessionStatus;
import com.drizzlepal.domains.auth.application.repository.SessionRepository;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties;
import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties.TokenStore.Provider;
import com.drizzlepal.domains.auth.infrastructure.config.condition.ConditionalOnAuthTokenStoreProvider;
import com.drizzlepal.domains.auth.infrastructure.exception.RedisAccessException;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.SessionAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionDO;

@Repository
@ConditionalOnAuthTokenStoreProvider(Provider.REDIS)
public class RedisSessionRepositoryImpl implements SessionRepository {

    private final StringRedisTemplate stringRedisTemplate;

    private final ObjectMapper objectMapper;

    private final AuthProperties authProperties;

    public RedisSessionRepositoryImpl(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper,
            AuthProperties authProperties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.authProperties = authProperties;
    }

    @Override
    public Session save(Session session) {
        SessionDO sessionDO = SessionAssembler.toDO(session);
        SessionDO existed = readSession(new SessionId(sessionDO.getId())).orElse(null);
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            sessionDO.setCreatedAt(now);
        } else {
            sessionDO.setCreatedAt(existed.getCreatedAt());
        }
        sessionDO.setUpdatedAt(now);
        writeSession(sessionDO);
        stringRedisTemplate.opsForSet().add(userSessionsKey(new UserId(sessionDO.getUserId())), sessionDO.getId());
        return session;
    }

    @Override
    public Optional<Session> findById(SessionId sessionId) {
        return readSession(sessionId).map(SessionAssembler::toDomain);
    }

    @Override
    public Optional<Session> findActiveById(SessionId sessionId) {
        return readSession(sessionId).map(SessionAssembler::toDomain).filter(this::isActive);
    }

    @Override
    public List<Session> findActiveByUserId(UserId userId) {
        List<String> sessionIds = new ArrayList<>();
        Optional.ofNullable(stringRedisTemplate.opsForSet().members(userSessionsKey(userId)))
                .ifPresent(sessionIds::addAll);
        List<Session> sessions = new ArrayList<>();
        for (String sessionId : sessionIds) {
            findById(new SessionId(sessionId)).filter(this::isActive).ifPresent(sessions::add);
        }
        return sessions;
    }

    @Override
    public void revokeById(SessionId sessionId) {
        readSession(sessionId).ifPresent(sessionDO -> {
            sessionDO.setStatus(SessionStatus.REVOKED.name());
            sessionDO.setRevokedAt(LocalDateTime.now());
            sessionDO.setUpdatedAt(LocalDateTime.now());
            writeSession(sessionDO);
        });
    }

    @Override
    public void revokeByUserId(UserId userId) {
        List<String> sessionIds = new ArrayList<>();
        Optional.ofNullable(stringRedisTemplate.opsForSet().members(userSessionsKey(userId)))
                .ifPresent(sessionIds::addAll);
        for (String sessionId : sessionIds) {
            revokeById(new SessionId(sessionId));
        }
    }

    private Optional<SessionDO> readSession(SessionId sessionId) {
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
                stringRedisTemplate.delete(sessionKey(new SessionId(sessionDO.getId())));
                return;
            }
            stringRedisTemplate.opsForValue().set(sessionKey(new SessionId(sessionDO.getId())), value, ttl);
        } catch (JsonProcessingException e) {
            throw new RedisAccessException("写入 Redis 会话失败", e);
        }
    }

    private boolean isActive(Session session) {
        return session.getStatus() == SessionStatus.ACTIVE && session.getRevokedAt() == null
                && session.getExpiresAt().isAfter(LocalDateTime.now());
    }

    private String sessionKey(SessionId sessionId) {
        return authProperties.getTokenStore().getSessionKeyPrefix() + sessionId.getValue();
    }

    private String userSessionsKey(UserId userId) {
        return authProperties.getTokenStore().getUserSessionSetPrefix() + userId.getValue();
    }
}
