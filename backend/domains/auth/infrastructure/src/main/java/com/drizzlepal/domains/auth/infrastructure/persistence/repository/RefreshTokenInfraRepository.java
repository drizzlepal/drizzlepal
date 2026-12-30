package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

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
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RefreshTokenInfraMapper;

import java.time.Duration;

@Repository
@ConditionalOnProperty(name = "drizzlepal.auth.tokenStore.provider", havingValue = "DB", matchIfMissing = true)
public class RefreshTokenInfraRepository
        extends BaseMybatisPlusRepository<RefreshTokenInfraMapper, RefreshTokenInfraDataObj>
        implements RefreshTokenRepositoryDomainRepository {

    /** 刷新令牌撤销宽限期（分钟）。 */
    private static final int REVOKED_GRACE_PERIOD_MINUTES = 5;

    /** 刷新令牌 Mapper。 */
    private final RefreshTokenInfraMapper refreshTokenMapper;

    /** 构造RefreshTokenInfraRepository。 */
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
    public Optional<RefreshTokenDomainAggregate> findByTokenHashIncludeRevoked(String tokenHash) {
        RefreshTokenInfraDataObj refreshTokenDO = refreshTokenMapper.selectOne(
                new LambdaQueryWrapper<RefreshTokenInfraDataObj>()
                        .eq(RefreshTokenInfraDataObj::getTokenHash, tokenHash)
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
        LocalDateTime now = LocalDateTime.now();
        refreshTokenMapper.update(null,
                new LambdaUpdateWrapper<RefreshTokenInfraDataObj>()
                        .eq(RefreshTokenInfraDataObj::getId, refreshTokenId.getValue())
                        .set(RefreshTokenInfraDataObj::getRevokedAt, now)
                        .set(RefreshTokenInfraDataObj::getRevokedGraceExpiresAt,
                                now.plus(Duration.ofMinutes(REVOKED_GRACE_PERIOD_MINUTES)))
                        .set(RefreshTokenInfraDataObj::isUsedInGracePeriod, false));
    }

    @Override
    public void revokeBySessionId(SessionIdDomainValueObj sessionId) {
        refreshTokenMapper.update(null,
                new LambdaUpdateWrapper<RefreshTokenInfraDataObj>()
                        .eq(RefreshTokenInfraDataObj::getSessionId, sessionId.getValue())
                        .set(RefreshTokenInfraDataObj::getRevokedAt, LocalDateTime.now()));
    }

}
