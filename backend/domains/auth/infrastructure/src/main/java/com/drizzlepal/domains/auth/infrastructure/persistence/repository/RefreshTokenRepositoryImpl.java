package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.drizzlepal.domains.auth.application.model.RefreshToken;
import com.drizzlepal.domains.auth.application.model.RefreshTokenId;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.application.repository.RefreshTokenRepository;
import com.drizzlepal.domains.auth.infrastructure.config.AuthProperties.TokenStore.Provider;
import com.drizzlepal.domains.auth.infrastructure.config.condition.ConditionalOnAuthTokenStoreProvider;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.RefreshTokenAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RefreshTokenMapper;

@Repository
@ConditionalOnAuthTokenStoreProvider(value = Provider.DB, matchIfMissing = true)
public class RefreshTokenRepositoryImpl extends BaseMybatisPlusRepository<RefreshTokenMapper, RefreshTokenDO>
        implements
            RefreshTokenRepository {

    private final RefreshTokenMapper refreshTokenMapper;

    public RefreshTokenRepositoryImpl(RefreshTokenMapper refreshTokenMapper) {
        super(refreshTokenMapper);
        this.refreshTokenMapper = refreshTokenMapper;
    }

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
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
    public Optional<RefreshToken> findById(RefreshTokenId refreshTokenId) {
        RefreshTokenDO refreshTokenDO = refreshTokenMapper.selectById(refreshTokenId.getValue());
        if (refreshTokenDO == null) {
            return Optional.empty();
        }
        return Optional.of(RefreshTokenAssembler.toDomain(refreshTokenDO));
    }

    @Override
    public Optional<RefreshToken> findActiveByTokenHash(String tokenHash) {
        RefreshTokenDO refreshTokenDO = refreshTokenMapper
                .selectOne(new LambdaQueryWrapper<RefreshTokenDO>().eq(RefreshTokenDO::getTokenHash, tokenHash)
                        .isNull(RefreshTokenDO::getRevokedAt).gt(RefreshTokenDO::getExpiresAt, LocalDateTime.now()));
        if (refreshTokenDO == null) {
            return Optional.empty();
        }
        return Optional.of(RefreshTokenAssembler.toDomain(refreshTokenDO));
    }

    @Override
    public Optional<RefreshToken> findActiveBySessionId(SessionId sessionId) {
        RefreshTokenDO refreshTokenDO = refreshTokenMapper.selectOne(
                new LambdaQueryWrapper<RefreshTokenDO>().eq(RefreshTokenDO::getSessionId, sessionId.getValue())
                        .isNull(RefreshTokenDO::getRevokedAt).gt(RefreshTokenDO::getExpiresAt, LocalDateTime.now()));
        if (refreshTokenDO == null) {
            return Optional.empty();
        }
        return Optional.of(RefreshTokenAssembler.toDomain(refreshTokenDO));
    }

    @Override
    public void revokeById(RefreshTokenId refreshTokenId) {
        refreshTokenMapper.update(null,
                new LambdaUpdateWrapper<RefreshTokenDO>().eq(RefreshTokenDO::getId, refreshTokenId.getValue())
                        .set(RefreshTokenDO::getRevokedAt, LocalDateTime.now()));
    }

    @Override
    public void revokeBySessionId(SessionId sessionId) {
        refreshTokenMapper.update(null,
                new LambdaUpdateWrapper<RefreshTokenDO>().eq(RefreshTokenDO::getSessionId, sessionId.getValue())
                        .set(RefreshTokenDO::getRevokedAt, LocalDateTime.now()));
    }

}
