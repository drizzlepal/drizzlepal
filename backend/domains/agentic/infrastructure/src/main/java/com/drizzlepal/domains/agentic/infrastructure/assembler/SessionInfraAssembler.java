package com.drizzlepal.domains.agentic.infrastructure.assembler;

import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatusDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.SessionInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

/** 会话聚合与数据对象转换器。 */
public final class SessionInfraAssembler implements InfrastructureAssembler {

    private SessionInfraAssembler() {}

    /**
     * 将会话聚合转换为数据对象。
     */
    public static SessionInfraDataObj toDO(SessionDomainAggregate session) {
        SessionInfraDataObj sessionDO = new SessionInfraDataObj();
        sessionDO.setId(session.getId().getValue().toString());
        sessionDO.setTitle(session.getTitle());
        sessionDO.setProviderId(session.getProviderId().getValue().toString());
        sessionDO.setModel(session.getModel());
        sessionDO.setUserId(session.getUserId());
        sessionDO.setStatus(session.getStatus().name());
        sessionDO.setMessageCount(session.getMessageCount());
        sessionDO.setCreatedBy(session.getCreatedBy());
        sessionDO.setCreatedAt(session.getCreatedAt());
        sessionDO.setUpdatedBy(session.getUpdatedBy());
        sessionDO.setUpdatedAt(session.getUpdatedAt());
        sessionDO.setDeletedBy(session.getDeletedBy());
        sessionDO.setDeletedAt(session.getDeletedAt());
        sessionDO.setDeleted(session.isDeleted());
        return sessionDO;
    }

    /**
     * 将会话数据对象转换为聚合（不含消息列表）。
     */
    public static SessionDomainAggregate toDomain(SessionInfraDataObj sessionDO) {
        SessionDomainAggregate session = new SessionDomainAggregate(
                new SessionIdDomainValueObj(java.util.UUID.fromString(sessionDO.getId())), sessionDO.getTitle(),
                new ProviderIdDomainValueObj(java.util.UUID.fromString(sessionDO.getProviderId())),
                sessionDO.getModel(), sessionDO.getUserId(),
                SessionStatusDomainAggregate.valueOf(sessionDO.getStatus()),
                sessionDO.getMessageCount() != null ? sessionDO.getMessageCount() : 0);
        session.setCreatedBy(sessionDO.getCreatedBy());
        session.setCreatedAt(sessionDO.getCreatedAt());
        session.setUpdatedBy(sessionDO.getUpdatedBy());
        session.setUpdatedAt(sessionDO.getUpdatedAt());
        session.setDeletedBy(sessionDO.getDeletedBy());
        session.setDeletedAt(sessionDO.getDeletedAt());
        session.setDeleted(Boolean.TRUE.equals(sessionDO.getDeleted()));
        return session;
    }
}