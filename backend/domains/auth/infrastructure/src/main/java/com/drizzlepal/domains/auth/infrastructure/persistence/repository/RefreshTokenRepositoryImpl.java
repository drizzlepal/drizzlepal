package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.RefreshTokenRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.RefreshTokenAssembler;
import com.drizzlepal.domains.auth.infrastructure.config.ConditionalOnAuthTokenStoreProvider;
import com.drizzlepal.domains.auth.infrastructure.config.ProviderDomainAggregate;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RefreshTokenMapper;

@Repository
@ConditionalOnAuthTokenStoreProvider(value = ProviderDomainAggregate.DB, matchIfMissing = true)
public class RefreshTokenRepositoryImpl extends BaseMybatisPlusRepository<RefreshTokenMapper, RefreshTokenDO>
        implements RefreshTokenRepositoryDomainRepository {

    private final RefreshTokenMapper refreshTokenMapper;

    public RefreshTokenRepositoryImpl(RefreshTokenMapper refreshTokenMapper) {
        super(refreshTokenMapper);
        this.refreshTokenMapper = refreshTokenMapper;
    }

    @Override
    public RefreshTokenDomainAggregate save(RefreshTokenDomainAggregate refreshToken) {
        RefreshTokenDO refreshTokenDO = RefreshTokenAssembler.toDO(refreshToken);
        RefreshTokenDO existed = refreshTokenMapper.selectById(refreshTokenDO.getId());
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
        RefreshTokenDO refreshTokenDO = refreshTokenMapper.selectById(refreshTokenId.getValue());
        if (refreshTokenDO == null) {
            return Optional.empty();
        }
        return Optional.of(RefreshTokenAssembler.toDomain(refreshTokenDO));
    }

    @Override
    public Optional<RefreshTokenDomainAggregate> findActiveByTokenHash(String tokenHash) {
        RefreshTokenDO refreshTokenDO = refreshTokenMapper
                .selectOne(new LambdaQueryWrapper<RefreshTokenDO>().eq(RefreshTokenDO::getTokenHash, tokenHash)
                        .isNull(RefreshTokenDO::getRevokedAt).gt(RefreshTokenDO::getExpiresAt, LocalDateTime.now()));
        if (refreshTokenDO == null) {
            return Optional.empty();
        }
        return Optional.of(RefreshTokenAssembler.toDomain(refreshTokenDO));
    }

    @Override
    public Optional<RefreshTokenDomainAggregate> findActiveBySessionId(SessionIdDomainValueObj sessionId) {
        RefreshTokenDO refreshTokenDO = refreshTokenMapper.selectOne(
                new LambdaQueryWrapper<RefreshTokenDO>().eq(RefreshTokenDO::getSessionId, sessionId.getValue())
                        .isNull(RefreshTokenDO::getRevokedAt).gt(RefreshTokenDO::getExpiresAt, LocalDateTime.now()));
        if (refreshTokenDO == null) {
            return Optional.empty();
        }
        return Optional.of(RefreshTokenAssembler.toDomain(refreshTokenDO));
    }

    @Override
    public void revokeById(RefreshTokenIdDomainValueObj refreshTokenId) {
        refreshTokenMapper.update(null,
                new LambdaUpdateWrapper<RefreshTokenDO>().eq(RefreshTokenDO::getId, refreshTokenId.getValue())
                        .set(RefreshTokenDO::getRevokedAt, LocalDateTime.now()));
    }

    @Override
    public void revokeBySessionId(SessionIdDomainValueObj sessionId) {
        refreshTokenMapper.update(null,
                new LambdaUpdateWrapper<RefreshTokenDO>().eq(RefreshTokenDO::getSessionId, sessionId.getValue())
                        .set(RefreshTokenDO::getRevokedAt, LocalDateTime.now()));
    }

}
