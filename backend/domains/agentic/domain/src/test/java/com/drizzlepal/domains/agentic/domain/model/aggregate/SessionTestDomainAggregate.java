package com.drizzlepal.domains.agentic.domain.model.aggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link SessionDomainAggregate} 领域聚合单元测试。 */
class SessionTestDomainAggregate {

    @Test
    void create_shouldSetDefaultsAndMarkCreated() {
        ProviderIdDomainValueObj providerId = ProviderIdDomainValueObj.newId();
        SessionDomainAggregate session = SessionDomainAggregate.create("对话标题", providerId, "gpt-4", "user-1");

        assertNotNull(session.getId());
        assertEquals("对话标题", session.getTitle());
        assertSame(providerId, session.getProviderId());
        assertEquals("gpt-4", session.getModel());
        assertEquals("user-1", session.getUserId());
        assertTrue(session.isActive());
        assertEquals(0, session.getMessageCount());
        assertEquals("user-1", session.getCreatedBy());
        assertNull(session.getDeletedBy());
    }

    @Test
    void updateTitle_andUpdateModel_shouldPersist() {
        SessionDomainAggregate session = SessionDomainAggregate.create("旧标题", ProviderIdDomainValueObj.newId(),
                "gpt-3.5", "user-1");
        session.updateTitle("新标题");
        session.updateModel("gpt-4");

        assertEquals("新标题", session.getTitle());
        assertEquals("gpt-4", session.getModel());
        assertNotNull(session.getUpdatedBy());
    }

    @Test
    void archiveAndRestore_shouldToggleStatus() {
        SessionDomainAggregate session = SessionDomainAggregate.create("标题", ProviderIdDomainValueObj.newId(), "gpt-4",
                "user-1");

        session.archive();
        assertTrue(session.isArchived());
        assertFalse(session.isActive());

        session.restore();
        assertTrue(session.isActive());
        assertFalse(session.isArchived());
    }

    @Test
    void archive_whenAlreadyArchived_shouldBeIdempotent() {
        SessionDomainAggregate session = SessionDomainAggregate.create("标题", ProviderIdDomainValueObj.newId(), "gpt-4",
                "user-1");
        session.archive();
        int countBefore = session.getMessageCount();
        session.archive();
        assertTrue(session.isArchived());
        assertEquals(countBefore, session.getMessageCount());
    }

    @Test
    void delete_shouldSoftMarkDeleted() {
        SessionDomainAggregate session = SessionDomainAggregate.create("标题", ProviderIdDomainValueObj.newId(), "gpt-4",
                "user-1");
        session.delete();

        assertTrue(session.isDeleted());
        assertNotNull(session.getDeletedBy());
        assertNotNull(session.getDeletedAt());
    }

    @Test
    void addUserAndAssistantMessage_shouldTrackCount() {
        SessionDomainAggregate session = SessionDomainAggregate.create("标题", ProviderIdDomainValueObj.newId(), "gpt-4",
                "user-1");

        session.addUserMessage("你好");
        session.addAssistantMessage("你好！", 10);
        session.addSystemMessage("系统提示");

        assertEquals(3, session.getMessageCount());
        assertEquals(3, session.getMessages().size());
        assertTrue(session.isOwnedBy("user-1"));
        assertFalse(session.isOwnedBy("other"));
    }

    @Test
    void getRecentMessages_shouldLimitCount() {
        SessionDomainAggregate session = SessionDomainAggregate.create("标题", ProviderIdDomainValueObj.newId(), "gpt-4",
                "user-1");
        session.addUserMessage("m1");
        session.addUserMessage("m2");
        session.addUserMessage("m3");

        assertEquals(2, session.getRecentMessages(2).size());
        assertEquals(3, session.getRecentMessages(10).size());
    }

    @Test
    void create_blankTitle_shouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> SessionDomainAggregate.create("   ", ProviderIdDomainValueObj.newId(), "gpt-4", "user-1"));
    }

    @Test
    void create_blankUserId_shouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> SessionDomainAggregate.create("标题", ProviderIdDomainValueObj.newId(), "gpt-4", "   "));
    }

    @Test
    void sessionId_ofString_shouldParse() {
        SessionIdDomainValueObj id = SessionIdDomainValueObj.of("550e8400-e29b-41d4-a716-446655440000");
        assertEquals("550e8400-e29b-41d4-a716-446655440000", id.toString());
    }

    @Test
    void fullConstructor_shouldDefaultStatusAndNormalizeMessageCount() {
        // status 为 null → 默认 ACTIVE；messageCount 为负 → 归零
        SessionDomainAggregate session = new SessionDomainAggregate(SessionIdDomainValueObj.newId(), "标题",
                ProviderIdDomainValueObj.newId(), "gpt-4", "user-1", null, -5);
        assertTrue(session.isActive());
        assertEquals(0, session.getMessageCount());
    }

    @Test
    void restore_whenAlreadyActive_shouldBeIdempotent() {
        SessionDomainAggregate session = SessionDomainAggregate.create("标题", ProviderIdDomainValueObj.newId(), "gpt-4",
                "user-1");
        session.restore();
        assertTrue(session.isActive());
    }

    @Test
    void setMessagesInternal_shouldReplaceAndCount() {
        SessionDomainAggregate session = SessionDomainAggregate.create("标题", ProviderIdDomainValueObj.newId(), "gpt-4",
                "user-1");
        session.setMessagesInternal(null);
        assertEquals(0, session.getMessageCount());

        List<ChatMessageDomainAggregate> messages = new ArrayList<>();
        messages.add(ChatMessageDomainAggregate.createUserMessage(session.getId(), "m1"));
        messages.add(ChatMessageDomainAggregate.createAssistantMessage(session.getId(), "m2", 5));
        session.setMessagesInternal(messages);
        assertEquals(2, session.getMessageCount());
        assertEquals(2, session.getMessages().size());
        // 不可变视图：直接修改外部列表不影响内部
        messages.clear();
        assertEquals(2, session.getMessages().size());
    }
}
