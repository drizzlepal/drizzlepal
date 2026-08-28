package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.drizzlepal.domains.auth.application.model.Session;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.application.model.SessionStatus;
import com.drizzlepal.domains.auth.application.repository.SessionRepository;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties.TokenStore.Provider;
import com.drizzlepal.domains.auth.infrastructure.config.condition.ConditionalOnAuthTokenStoreProvider;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.SessionAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SessionMapper;

@Repository
@ConditionalOnAuthTokenStoreProvider(value = Provider.DB, matchIfMissing = true)
public class SessionRepositoryImpl extends BaseMybatisPlusRepository<SessionMapper, SessionDO>
        implements
            SessionRepository {

    private final SessionMapper sessionMapper;

    public SessionRepositoryImpl(SessionMapper sessionMapper) {
        super(sessionMapper);
        this.sessionMapper = sessionMapper;
    }

    @Override
    public Session save(Session session) {
        SessionDO sessionDO = SessionAssembler.toDO(session);
        SessionDO existed = sessionMapper.selectById(sessionDO.getId());
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            sessionDO.setCreatedAt(now);
            sessionDO.setUpdatedAt(now);
            sessionMapper.insert(sessionDO);
        } else {
            sessionDO.setCreatedAt(existed.getCreatedAt());
            sessionDO.setUpdatedAt(now);
            sessionMapper.updateById(sessionDO);
        }
        return session;
    }

    @Override
    public Optional<Session> findById(SessionId sessionId) {
        SessionDO sessionDO = sessionMapper.selectById(sessionId.getValue());
        if (sessionDO == null) {
            return Optional.empty();
        }
        return Optional.of(SessionAssembler.toDomain(sessionDO));
    }

    @Override
    public Optional<Session> findActiveById(SessionId sessionId) {
        SessionDO sessionDO = sessionMapper.selectOne(new LambdaQueryWrapper<SessionDO>()
                .eq(SessionDO::getId, sessionId.getValue()).eq(SessionDO::getStatus, SessionStatus.ACTIVE.name())
                .gt(SessionDO::getExpiresAt, LocalDateTime.now()));
        if (sessionDO == null) {
            return Optional.empty();
        }
        return Optional.of(SessionAssembler.toDomain(sessionDO));
    }

    @Override
    public List<Session> findActiveByUserId(UserId userId) {
        List<SessionDO> sessionDOS = sessionMapper.selectList(new LambdaQueryWrapper<SessionDO>()
                .eq(SessionDO::getUserId, userId.getValue()).eq(SessionDO::getStatus, SessionStatus.ACTIVE.name())
                .gt(SessionDO::getExpiresAt, LocalDateTime.now()));
        return sessionDOS.stream().map(SessionAssembler::toDomain).toList();
    }

    @Override
    public void revokeById(SessionId sessionId) {
        sessionMapper.update(null, new LambdaUpdateWrapper<SessionDO>().eq(SessionDO::getId, sessionId.getValue())
                .set(SessionDO::getStatus, SessionStatus.REVOKED.name())
                .set(SessionDO::getRevokedAt, LocalDateTime.now()).set(SessionDO::getUpdatedAt, LocalDateTime.now()));
    }

    @Override
    public void revokeByUserId(UserId userId) {
        sessionMapper.update(null, new LambdaUpdateWrapper<SessionDO>().eq(SessionDO::getUserId, userId.getValue())
                .eq(SessionDO::getStatus, SessionStatus.ACTIVE.name())
                .set(SessionDO::getStatus, SessionStatus.REVOKED.name())
                .set(SessionDO::getRevokedAt, LocalDateTime.now()).set(SessionDO::getUpdatedAt, LocalDateTime.now()));
    }

}
