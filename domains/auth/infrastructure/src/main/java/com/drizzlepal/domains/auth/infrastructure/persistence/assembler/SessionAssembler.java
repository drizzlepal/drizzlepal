package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import com.drizzlepal.domains.auth.application.model.Session;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.application.model.SessionStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionDO;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class SessionAssembler implements InfrastructureAssembler {

    private SessionAssembler() {}

    /**
     * 将会话转换为数据对象。
     *
     * @param session
     *        会话
     * @return 会话数据对象
     */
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

    /**
     * 将会话数据对象转换为领域模型。
     *
     * @param sessionDO
     *        会话数据对象
     * @return 会话
     */
    public static Session toDomain(SessionDO sessionDO) {
        return new Session(new SessionId(sessionDO.getId()), new UserId(sessionDO.getUserId()),
                sessionDO.getDeviceType(), sessionDO.getDeviceId(), sessionDO.getClientIp(), sessionDO.getUserAgent(),
                SessionStatus.valueOf(sessionDO.getStatus()), sessionDO.getIssuedAt(), sessionDO.getLastAccessAt(),
                sessionDO.getExpiresAt(), sessionDO.getRevokedAt());
    }

}
