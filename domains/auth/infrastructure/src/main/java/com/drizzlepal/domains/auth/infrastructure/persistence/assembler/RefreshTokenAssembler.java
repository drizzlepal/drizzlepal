package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import com.drizzlepal.domains.auth.application.model.RefreshToken;
import com.drizzlepal.domains.auth.application.model.RefreshTokenId;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenDO;

public final class RefreshTokenAssembler {

    private RefreshTokenAssembler() {}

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
