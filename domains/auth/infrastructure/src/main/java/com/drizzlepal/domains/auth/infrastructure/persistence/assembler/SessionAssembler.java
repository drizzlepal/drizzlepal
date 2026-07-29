package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import com.drizzlepal.domains.auth.domain.model.Session;
import com.drizzlepal.domains.auth.domain.model.SessionId;
import com.drizzlepal.domains.auth.domain.model.SessionStatus;
import com.drizzlepal.domains.auth.domain.model.UserId;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionDO;

public final class SessionAssembler {

    private SessionAssembler() {
    }

    public static SessionDO toDO(Session session) {
        SessionDO sessionDO = new SessionDO();
        sessionDO.setId(session.getId().getValue());
        sessionDO.setUserId(session.getUserId().getValue());
        sessionDO.setDeviceType(session.getDeviceType());
        sessionDO.setDeviceId(session.getDeviceId());
        sessionDO.setClientIp(session.getClientIp());
        sessionDO.setUserAgent(session.getUserAgent());
        sessionDO.setStatus(session.getStatus().name());
        sessionDO.setIssuedAt(session.getIssuedAt());
        sessionDO.setLastAccessAt(session.getLastAccessAt());
        sessionDO.setExpiresAt(session.getExpiresAt());
        sessionDO.setRevokedAt(session.getRevokedAt());
        return sessionDO;
    }

    public static Session toDomain(SessionDO sessionDO) {
        return new Session(new SessionId(sessionDO.getId()), new UserId(sessionDO.getUserId()),
                sessionDO.getDeviceType(), sessionDO.getDeviceId(), sessionDO.getClientIp(), sessionDO.getUserAgent(),
                SessionStatus.valueOf(sessionDO.getStatus()), sessionDO.getIssuedAt(), sessionDO.getLastAccessAt(),
                sessionDO.getExpiresAt(), sessionDO.getRevokedAt());
    }

}
