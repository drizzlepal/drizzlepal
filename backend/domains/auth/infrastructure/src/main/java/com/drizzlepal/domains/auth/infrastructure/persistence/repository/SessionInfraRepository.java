package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.SessionInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.config.ProviderInfraConfig;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SessionInfraMapper;

@Repository
@ConditionalOnProperty(name = "drizzlepal.auth.tokenStore.provider", havingValue = "DB", matchIfMissing = true)
public class SessionInfraRepository extends BaseMybatisPlusRepository<SessionInfraMapper, SessionInfraDataObj>
        implements
            SessionRepositoryDomainRepository,
            InfrastructureRepository {

    private final SessionInfraMapper sessionMapper;

    public SessionInfraRepository(SessionInfraMapper sessionMapper) {
        super(sessionMapper);
        this.sessionMapper = sessionMapper;
    }

    @Override
    public SessionDomainAggregate save(SessionDomainAggregate session) {
        SessionInfraDataObj sessionDO = SessionInfraAssembler.toDO(session);
        SessionInfraDataObj existed = sessionMapper.selectById(sessionDO.getId());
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
        SessionInfraDataObj sessionDO = sessionMapper.selectById(sessionId.getValue());
        if (sessionDO == null) {
            return Optional.empty();
        }
        return Optional.of(SessionInfraAssembler.toDomain(sessionDO));
    }

    @Override
    public Optional<SessionDomainAggregate> findActiveById(SessionIdDomainValueObj sessionId) {
        SessionInfraDataObj sessionDO = sessionMapper.selectOne(
                new LambdaQueryWrapper<SessionInfraDataObj>().eq(SessionInfraDataObj::getId, sessionId.getValue())
                        .eq(SessionInfraDataObj::getStatus, SessionStatusDomainValueObj.ACTIVE.name())
                        .gt(SessionInfraDataObj::getExpiresAt, LocalDateTime.now()));
        if (sessionDO == null) {
            return Optional.empty();
        }
        return Optional.of(SessionInfraAssembler.toDomain(sessionDO));
    }

    @Override
    public List<SessionDomainAggregate> findActiveByUserId(UserIdDomainValueObj userId) {
        List<SessionInfraDataObj> sessionDOS = sessionMapper.selectList(
                new LambdaQueryWrapper<SessionInfraDataObj>().eq(SessionInfraDataObj::getUserId, userId.getValue())
                        .eq(SessionInfraDataObj::getStatus, SessionStatusDomainValueObj.ACTIVE.name())
                        .gt(SessionInfraDataObj::getExpiresAt, LocalDateTime.now()));
        return sessionDOS.stream().map(SessionInfraAssembler::toDomain).toList();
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
