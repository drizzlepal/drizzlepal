package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.SessionAssembler;
import com.drizzlepal.domains.auth.infrastructure.config.ConditionalOnAuthTokenStoreProvider;
import com.drizzlepal.domains.auth.infrastructure.config.ProviderDomainAggregate;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SessionMapper;

@Repository
@ConditionalOnAuthTokenStoreProvider(value = ProviderDomainAggregate.DB, matchIfMissing = true)
public class SessionRepositoryImpl extends BaseMybatisPlusRepository<SessionMapper, SessionDO>
        implements SessionRepositoryDomainRepository {

    private final SessionMapper sessionMapper;

    public SessionRepositoryImpl(SessionMapper sessionMapper) {
        super(sessionMapper);
        this.sessionMapper = sessionMapper;
    }

    @Override
    public SessionDomainAggregate save(SessionDomainAggregate session) {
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
    public Optional<SessionDomainAggregate> findById(SessionIdDomainValueObj sessionId) {
        SessionDO sessionDO = sessionMapper.selectById(sessionId.getValue());
        if (sessionDO == null) {
            return Optional.empty();
        }
        return Optional.of(SessionAssembler.toDomain(sessionDO));
    }

    @Override
    public Optional<SessionDomainAggregate> findActiveById(SessionIdDomainValueObj sessionId) {
        SessionDO sessionDO = sessionMapper.selectOne(new LambdaQueryWrapper<SessionDO>()
                .eq(SessionDO::getId, sessionId.getValue()).eq(SessionDO::getStatus, SessionStatusDomainValueObj.ACTIVE.name())
                .gt(SessionDO::getExpiresAt, LocalDateTime.now()));
        if (sessionDO == null) {
            return Optional.empty();
        }
        return Optional.of(SessionAssembler.toDomain(sessionDO));
    }

    @Override
    public List<SessionDomainAggregate> findActiveByUserId(UserIdDomainValueObj userId) {
        List<SessionDO> sessionDOS = sessionMapper.selectList(new LambdaQueryWrapper<SessionDO>()
                .eq(SessionDO::getUserId, userId.getValue()).eq(SessionDO::getStatus, SessionStatusDomainValueObj.ACTIVE.name())
                .gt(SessionDO::getExpiresAt, LocalDateTime.now()));
        return sessionDOS.stream().map(SessionAssembler::toDomain).toList();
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

}
