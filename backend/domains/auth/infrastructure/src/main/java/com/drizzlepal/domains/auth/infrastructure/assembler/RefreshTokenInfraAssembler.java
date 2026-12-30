package com.drizzlepal.domains.auth.infrastructure.assembler;

import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenInfraDataObj;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class RefreshTokenInfraAssembler implements InfrastructureAssembler {

    private RefreshTokenInfraAssembler() {}

    /**
     * 将刷新令牌转换为数据对象。
     *
     * @param refreshToken
     *        刷新令牌
     * @return 刷新令牌数据对象
     */
    public static RefreshTokenInfraDataObj toDO(RefreshTokenDomainAggregate refreshToken) {
        RefreshTokenInfraDataObj refreshTokenDO = new RefreshTokenInfraDataObj();
        refreshTokenDO.setId(refreshToken.getId().getValue());
        refreshTokenDO.setSessionId(refreshToken.getSessionId().getValue());
        refreshTokenDO.setTokenHash(refreshToken.getTokenHash());
        refreshTokenDO.setExpiresAt(refreshToken.getExpiresAt());
        refreshTokenDO.setRotatedFromId(
                refreshToken.getRotatedFromId() == null ? null : refreshToken.getRotatedFromId().getValue());
        refreshTokenDO.setRevokedAt(refreshToken.getRevokedAt());
        refreshTokenDO.setRevokedGraceExpiresAt(refreshToken.getRevokedGraceExpiresAt());
        refreshTokenDO.setUsedInGracePeriod(refreshToken.isUsedInGracePeriod());
        return refreshTokenDO;
    }

    /**
     * 将刷新令牌数据对象转换为领域模型。
     *
     * @param refreshTokenDO
     *        刷新令牌数据对象
     * @return 刷新令牌
     */
    public static RefreshTokenDomainAggregate toDomain(RefreshTokenInfraDataObj refreshTokenDO) {
        return new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj(refreshTokenDO.getId()),
                new SessionIdDomainValueObj(refreshTokenDO.getSessionId()), refreshTokenDO.getTokenHash(),
                refreshTokenDO.getExpiresAt(),
                refreshTokenDO.getRotatedFromId() == null
                        ? null
                        : new RefreshTokenIdDomainValueObj(refreshTokenDO.getRotatedFromId()),
                refreshTokenDO.getRevokedAt(),
                refreshTokenDO.getRevokedGraceExpiresAt(),
                refreshTokenDO.isUsedInGracePeriod());
    }

}
