package com.drizzlepal.domains.auth.infrastructure.assembler;

import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionInfraDataObj;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class SessionInfraAssembler implements InfrastructureAssembler {

    private SessionInfraAssembler() {}

    /**
     * 将会话转换为数据对象。
     *
     * @param session
     *        会话
     * @return 会话数据对象
     */
    public static SessionInfraDataObj toDO(SessionDomainAggregate session) {
        SessionInfraDataObj sessionDO = new SessionInfraDataObj();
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
    public static SessionDomainAggregate toDomain(SessionInfraDataObj sessionDO) {
        return new SessionDomainAggregate(new SessionIdDomainValueObj(sessionDO.getId()),
                new UserIdDomainValueObj(sessionDO.getUserId()), sessionDO.getDeviceType(), sessionDO.getDeviceId(),
                sessionDO.getClientIp(), sessionDO.getUserAgent(),
                SessionStatusDomainValueObj.valueOf(sessionDO.getStatus()), sessionDO.getIssuedAt(),
                sessionDO.getLastAccessAt(), sessionDO.getExpiresAt(), sessionDO.getRevokedAt());
    }

}
