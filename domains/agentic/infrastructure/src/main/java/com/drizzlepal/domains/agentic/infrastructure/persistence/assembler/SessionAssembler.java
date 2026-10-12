package com.drizzlepal.domains.agentic.infrastructure.persistence.assembler;

import com.drizzlepal.domains.agentic.domain.model.aggregate.Session;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatus;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.SessionDO;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

/** 会话聚合与数据对象转换器。 */
public final class SessionAssembler implements InfrastructureAssembler {

    private SessionAssembler() {}

    /**
     * 将会话聚合转换为数据对象。
     */
    public static SessionDO toDO(Session session) {
        SessionDO sessionDO = new SessionDO();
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
    public static Session toDomain(SessionDO sessionDO) {
        Session session = new Session(
                new SessionId(java.util.UUID.fromString(sessionDO.getId())),
                sessionDO.getTitle(),
                new ProviderId(java.util.UUID.fromString(sessionDO.getProviderId())),
                sessionDO.getModel(),
                sessionDO.getUserId(),
                SessionStatus.valueOf(sessionDO.getStatus()),
                sessionDO.getMessageCount() != null ? sessionDO.getMessageCount() : 0
        );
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