package com.drizzlepal.domains.agentic.infrastructure.assembler;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.aggregate.SessionStatusDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.SessionInfraDataObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 会话基础设施组装器测试。 */
class SessionInfraAssemblerTest {

    @Test
    void toDO_shouldConvertDomainAggregateToDataObj() {
        SessionIdDomainValueObj id = new SessionIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));
        ProviderIdDomainValueObj providerId = new ProviderIdDomainValueObj(
                UUID.fromString("22222222-2222-2222-2222-222222222222"));
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);
        SessionDomainAggregate session = new SessionDomainAggregate(id, "我的会话", providerId, "gpt-4", "user-1",
                SessionStatusDomainAggregate.ACTIVE, 2);
        session.markCreated("user-1");
        session.markUpdated("user-1");

        TestIo.input("sessionId", id.getValue().toString());
        TestIo.input("sessionTitle", "我的会话");

        SessionInfraDataObj doObj = SessionInfraAssembler.toDO(session);

        TestIo.output("doId", doObj.getId());
        TestIo.output("doStatus", doObj.getStatus());

        assertNotNull(doObj);
        assertEquals("11111111-1111-1111-1111-111111111111", doObj.getId());
        assertEquals("我的会话", doObj.getTitle());
        assertEquals("22222222-2222-2222-2222-222222222222", doObj.getProviderId());
        assertEquals("gpt-4", doObj.getModel());
        assertEquals("user-1", doObj.getUserId());
        assertEquals("ACTIVE", doObj.getStatus());
        assertEquals(2, doObj.getMessageCount());
        assertEquals("user-1", doObj.getCreatedBy());
        assertNotNull(doObj.getCreatedAt());
        assertEquals("user-1", doObj.getUpdatedBy());
        assertNotNull(doObj.getUpdatedAt());
        assertFalse(doObj.getDeleted());
    }

    @Test
    void toDomain_shouldConvertDataObjToDomainAggregate() {
        SessionInfraDataObj doObj = new SessionInfraDataObj();
        doObj.setId("33333333-3333-3333-3333-333333333333");
        doObj.setTitle("归档会话");
        doObj.setProviderId("44444444-4444-4444-4444-444444444444");
        doObj.setModel("claude-4");
        doObj.setUserId("user-2");
        doObj.setStatus("ARCHIVED");
        doObj.setMessageCount(5);
        doObj.setCreatedBy("user-2");
        doObj.setCreatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));
        doObj.setUpdatedBy("user-2");
        doObj.setUpdatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));
        doObj.setDeletedBy("user-2");
        doObj.setDeletedAt(LocalDateTime.of(2026, 8, 13, 11, 0));
        doObj.setDeleted(true);

        TestIo.input("doId", doObj.getId());
        TestIo.input("doDeleted", doObj.getDeleted());

        SessionDomainAggregate session = SessionInfraAssembler.toDomain(doObj);

        TestIo.output("domainId", session.getId().getValue().toString());
        TestIo.output("domainDeleted", session.isDeleted());

        assertNotNull(session);
        assertEquals("33333333-3333-3333-3333-333333333333", session.getId().getValue().toString());
        assertEquals("归档会话", session.getTitle());
        assertEquals("44444444-4444-4444-4444-444444444444", session.getProviderId().getValue().toString());
        assertEquals("claude-4", session.getModel());
        assertEquals("user-2", session.getUserId());
        assertEquals(SessionStatusDomainAggregate.ARCHIVED, session.getStatus());
        assertEquals(5, session.getMessageCount());
        assertTrue(session.isArchived());
    }
}
