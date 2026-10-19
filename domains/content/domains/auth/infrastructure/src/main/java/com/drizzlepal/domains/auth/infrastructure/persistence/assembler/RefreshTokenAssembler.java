package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import com.drizzlepal.domains.auth.application.model.RefreshToken;
import com.drizzlepal.domains.auth.application.model.RefreshTokenId;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenDO;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class RefreshTokenAssembler implements InfrastructureAssembler {

    private RefreshTokenAssembler() {}

    /**
     * 将刷新令牌转换为数据对象。
     *
     * @param refreshToken
     *        刷新令牌
     * @return 刷新令牌数据对象
     */
    public static RefreshTokenDO toDO(RefreshToken refreshToken) {
        RefreshTokenDO refreshTokenDO = new RefreshTokenDO();
        refreshTokenDO.setId(refreshToken.getId().getValue());
        refreshTokenDO.setSessionId(refreshToken.getSessionId().getValue());
        refreshTokenDO.setTokenHash(refreshToken.getTokenHash());
        refreshTokenDO.setExpiresAt(refreshToken.getExpiresAt());
        refreshTokenDO.setRotatedFromId(
                refreshToken.getRotatedFromId() == null ? null : refreshToken.getRotatedFromId().getValue());
        refreshTokenDO.setRevokedAt(refreshToken.getRevokedAt());
        return refreshTokenDO;
    }

    /**
     * 将刷新令牌数据对象转换为领域模型。
     *
     * @param refreshTokenDO
     *        刷新令牌数据对象
     * @return 刷新令牌
     */
    public static RefreshToken toDomain(RefreshTokenDO refreshTokenDO) {
        return new RefreshToken(new RefreshTokenId(refreshTokenDO.getId()),
                new SessionId(refreshTokenDO.getSessionId()), refreshTokenDO.getTokenHash(),
                refreshTokenDO.getExpiresAt(),
                refreshTokenDO.getRotatedFromId() == null
                        ? null
                        : new RefreshTokenId(refreshTokenDO.getRotatedFromId()),
                refreshTokenDO.getRevokedAt());
    }

}
