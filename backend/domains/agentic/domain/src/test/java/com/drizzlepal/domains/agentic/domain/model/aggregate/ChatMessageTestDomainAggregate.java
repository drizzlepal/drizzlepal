package com.drizzlepal.domains.agentic.domain.model.aggregate;

import java.util.UUID;

import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRoleDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ChatMessageTestDomainAggregate implements DomainAggregate {

    @Test
    void shouldConstructWithAllFields() {
        ChatMessageDomainAggregate message = new ChatMessageDomainAggregate(
                MessageIdDomainValueObj.of(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                SessionIdDomainValueObj.newId(), MessageRoleDomainValueObj.ASSISTANT, "回复内容", 42,
                "{\"key\":\"value\"}");
        TestIo.input("role", "ASSISTANT");
        TestIo.output("content", message.getContent());
        assertEquals("回复内容", message.getContent());
        assertEquals(MessageRoleDomainValueObj.ASSISTANT, message.getRole());
        assertEquals(42, message.getTokens());
        assertEquals("{\"key\":\"value\"}", message.getMetadata());
        assertNotNull(message.getId());
        assertNotNull(message.getSessionId());
    }

    @Test
    void shouldDefaultRoleToUserWhenNull() {
        ChatMessageDomainAggregate message = new ChatMessageDomainAggregate(MessageIdDomainValueObj.newId(),
                SessionIdDomainValueObj.newId(), null, "内容", null, null);
        TestIo.input("role", (Object) null);
        TestIo.output("role", message.getRole().name());
        assertEquals(MessageRoleDomainValueObj.USER, message.getRole());
        assertTrue(message.isUser());
        assertFalse(message.isAssistant());
        assertFalse(message.isSystem());
        assertNull(message.getTokens());
        assertNull(message.getMetadata());
    }

    @Test
    void shouldThrowWhenContentIsBlank() {
        TestIo.input("content", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ChatMessageDomainAggregate(MessageIdDomainValueObj.newId(), SessionIdDomainValueObj.newId(),
                        MessageRoleDomainValueObj.USER, "  ", null, null));
    }

    @Test
    void shouldCreateFactoryMessages() {
        SessionIdDomainValueObj sessionId = SessionIdDomainValueObj.newId();
        ChatMessageDomainAggregate user = ChatMessageDomainAggregate.createUserMessage(sessionId, "用户消息");
        ChatMessageDomainAggregate assistant = ChatMessageDomainAggregate.createAssistantMessage(sessionId, "助手消息",
                20);
        ChatMessageDomainAggregate system = ChatMessageDomainAggregate.createSystemMessage(sessionId, "系统消息");
        TestIo.input("factories", "user/assistant/system");
        TestIo.output("userRole", user.getRole().name());
        assertEquals(MessageRoleDomainValueObj.USER, user.getRole());
        assertEquals("用户消息", user.getContent());
        assertNull(user.getTokens());
        assertEquals(MessageRoleDomainValueObj.ASSISTANT, assistant.getRole());
        assertEquals(20, assistant.getTokens());
        assertTrue(assistant.isAssistant());
        assertEquals(MessageRoleDomainValueObj.SYSTEM, system.getRole());
        assertTrue(system.isSystem());
    }

    @Test
    void shouldCompareEqualsByIdOnly() {
        UUID uuid = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        ChatMessageDomainAggregate message = new ChatMessageDomainAggregate(MessageIdDomainValueObj.of(uuid),
                SessionIdDomainValueObj.newId(), MessageRoleDomainValueObj.USER, "内容", null, null);
        ChatMessageDomainAggregate same = new ChatMessageDomainAggregate(MessageIdDomainValueObj.of(uuid),
                SessionIdDomainValueObj.newId(), MessageRoleDomainValueObj.ASSISTANT, "不同内容", 1, null);
        ChatMessageDomainAggregate diff = new ChatMessageDomainAggregate(MessageIdDomainValueObj.newId(),
                SessionIdDomainValueObj.newId(), MessageRoleDomainValueObj.USER, "内容", null, null);
        TestIo.input("sameId", true);
        TestIo.output("equalsSame", message.equals(same));
        assertEquals(message, same);
        assertEquals(message.hashCode(), same.hashCode());
        assertNotEquals(message, diff);
        assertTrue(message.equals(message));
        assertFalse(message.equals(null));
        assertFalse(message.equals("x"));
    }

}
