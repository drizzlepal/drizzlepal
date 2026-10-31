package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.RefreshTokenInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.config.ProviderInfraConfig;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RefreshTokenInfraMapper;

@Repository
@ConditionalOnProperty(name = "drizzlepal.auth.tokenStore.provider", havingValue = "DB", matchIfMissing = true)
public class RefreshTokenInfraRepository
        extends
            BaseMybatisPlusRepository<RefreshTokenInfraMapper, RefreshTokenInfraDataObj>
        implements
            RefreshTokenRepositoryDomainRepository,
            InfrastructureRepository {

    private final RefreshTokenInfraMapper refreshTokenMapper;

    public RefreshTokenInfraRepository(RefreshTokenInfraMapper refreshTokenMapper) {
        super(refreshTokenMapper);
        this.refreshTokenMapper = refreshTokenMapper;
    }

    @Override
    public RefreshTokenDomainAggregate save(RefreshTokenDomainAggregate refreshToken) {
        RefreshTokenInfraDataObj refreshTokenDO = RefreshTokenInfraAssembler.toDO(refreshToken);
        RefreshTokenInfraDataObj existed = refreshTokenMapper.selectById(refreshTokenDO.getId());
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            refreshTokenDO.setCreatedAt(now);
            refreshTokenMapper.insert(refreshTokenDO);
        } else {
            refreshTokenDO.setCreatedAt(existed.getCreatedAt());
            refreshTokenMapper.updateById(refreshTokenDO);
        }
        return refreshToken;
    }

    @Override
    public Optional<RefreshTokenDomainAggregate> findById(RefreshTokenIdDomainValueObj refreshTokenId) {
        RefreshTokenInfraDataObj refreshTokenDO = refreshTokenMapper.selectById(refreshTokenId.getValue());
        if (refreshTokenDO == null) {
            return Optional.empty();
        }
        return Optional.of(RefreshTokenInfraAssembler.toDomain(refreshTokenDO));
    }

    @Override
    public Optional<RefreshTokenDomainAggregate> findActiveByTokenHash(String tokenHash) {
        RefreshTokenInfraDataObj refreshTokenDO = refreshTokenMapper.selectOne(
                new LambdaQueryWrapper<RefreshTokenInfraDataObj>().eq(RefreshTokenInfraDataObj::getTokenHash, tokenHash)
                        .isNull(RefreshTokenInfraDataObj::getRevokedAt)
                        .gt(RefreshTokenInfraDataObj::getExpiresAt, LocalDateTime.now()));
        if (refreshTokenDO == null) {
            return Optional.empty();
        }
        return Optional.of(RefreshTokenInfraAssembler.toDomain(refreshTokenDO));
    }

    @Override
    public Optional<RefreshTokenDomainAggregate> findActiveBySessionId(SessionIdDomainValueObj sessionId) {
        RefreshTokenInfraDataObj refreshTokenDO = refreshTokenMapper
                .selectOne(new LambdaQueryWrapper<RefreshTokenInfraDataObj>()
                        .eq(RefreshTokenInfraDataObj::getSessionId, sessionId.getValue())
                        .isNull(RefreshTokenInfraDataObj::getRevokedAt)
                        .gt(RefreshTokenInfraDataObj::getExpiresAt, LocalDateTime.now()));
        if (refreshTokenDO == null) {
            return Optional.empty();
        }
        return Optional.of(RefreshTokenInfraAssembler.toDomain(refreshTokenDO));
    }

    @Override
    public void revokeById(RefreshTokenIdDomainValueObj refreshTokenId) {
        refreshTokenMapper.update(null,
                new LambdaUpdateWrapper<RefreshTokenInfraDataObj>()
                        .eq(RefreshTokenInfraDataObj::getId, refreshTokenId.getValue())
                        .set(RefreshTokenInfraDataObj::getRevokedAt, LocalDateTime.now()));
    }

    @Override
    public void revokeBySessionId(SessionIdDomainValueObj sessionId) {
        refreshTokenMapper.update(null,
                new LambdaUpdateWrapper<RefreshTokenInfraDataObj>()
                        .eq(RefreshTokenInfraDataObj::getSessionId, sessionId.getValue())
                        .set(RefreshTokenInfraDataObj::getRevokedAt, LocalDateTime.now()));
    }

}
