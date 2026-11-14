package com.drizzlepal.domains.agentic.infrastructure.assembler;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessageDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRoleDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ChatMessageInfraDataObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 消息基础设施组装器测试。 */
class ChatMessageAppInfraAssemblerTest {

    @Test
    void toDO_shouldConvertDomainAggregateToDataObj() {
        MessageIdDomainValueObj id = new MessageIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));
        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(
                UUID.fromString("22222222-2222-2222-2222-222222222222"));
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);
        ChatMessageDomainAggregate message = new ChatMessageDomainAggregate(id, sessionId,
                MessageRoleDomainValueObj.USER, "你好", 10, "{}");
        message.markCreated("user-1");
        message.markUpdated("user-1");

        TestIo.input("messageId", id.getValue().toString());
        TestIo.input("messageRole", "USER");

        ChatMessageInfraDataObj doObj = ChatMessageAppInfraAssembler.toDO(message);

        TestIo.output("doId", doObj.getId());
        TestIo.output("doRole", doObj.getRole());

        assertNotNull(doObj);
        assertEquals("11111111-1111-1111-1111-111111111111", doObj.getId());
        assertEquals("22222222-2222-2222-2222-222222222222", doObj.getSessionId());
        assertEquals("USER", doObj.getRole());
        assertEquals("你好", doObj.getContent());
        assertEquals(10, doObj.getTokens());
        assertEquals("{}", doObj.getMetadata());
        assertEquals("user-1", doObj.getCreatedBy());
        assertNotNull(doObj.getCreatedAt());
        assertEquals("user-1", doObj.getUpdatedBy());
        assertNotNull(doObj.getUpdatedAt());
        assertFalse(doObj.getDeleted());
    }

    @Test
    void toDomain_shouldConvertDataObjToDomainAggregate() {
        ChatMessageInfraDataObj doObj = new ChatMessageInfraDataObj();
        doObj.setId("33333333-3333-3333-3333-333333333333");
        doObj.setSessionId("44444444-4444-4444-4444-444444444444");
        doObj.setRole("ASSISTANT");
        doObj.setContent("好的");
        doObj.setTokens(20);
        doObj.setMetadata(null);
        doObj.setCreatedBy("user-2");
        doObj.setCreatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));
        doObj.setUpdatedBy("user-2");
        doObj.setUpdatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));
        doObj.setDeletedBy("user-2");
        doObj.setDeletedAt(LocalDateTime.of(2026, 8, 13, 11, 0));
        doObj.setDeleted(true);

        TestIo.input("doId", doObj.getId());
        TestIo.input("doDeleted", doObj.getDeleted());

        ChatMessageDomainAggregate message = ChatMessageAppInfraAssembler.toDomain(doObj);

        TestIo.output("domainId", message.getId().getValue().toString());
        TestIo.output("domainDeleted", message.isDeleted());

        assertNotNull(message);
        assertEquals("33333333-3333-3333-3333-333333333333", message.getId().getValue().toString());
        assertEquals("44444444-4444-4444-4444-444444444444", message.getSessionId().getValue().toString());
        assertEquals(MessageRoleDomainValueObj.ASSISTANT, message.getRole());
        assertEquals("好的", message.getContent());
        assertEquals(20, message.getTokens());
        assertNull(message.getMetadata());
        assertTrue(message.isAssistant());
        assertTrue(message.isDeleted());
    }
}
