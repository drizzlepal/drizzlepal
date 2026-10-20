package com.drizzlepal.domains.agentic.domain.model.aggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link Session} 领域聚合单元测试。 */
class SessionTest {

    @Test
    void create_shouldSetDefaultsAndMarkCreated() {
        ProviderId providerId = ProviderId.newId();
        Session session = Session.create("对话标题", providerId, "gpt-4", "user-1");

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
        Session session = Session.create("旧标题", ProviderId.newId(), "gpt-3.5", "user-1");
        session.updateTitle("新标题");
        session.updateModel("gpt-4");

        assertEquals("新标题", session.getTitle());
        assertEquals("gpt-4", session.getModel());
        assertNotNull(session.getUpdatedBy());
    }

    @Test
    void archiveAndRestore_shouldToggleStatus() {
        Session session = Session.create("标题", ProviderId.newId(), "gpt-4", "user-1");

        session.archive();
        assertTrue(session.isArchived());
        assertFalse(session.isActive());

        session.restore();
        assertTrue(session.isActive());
        assertFalse(session.isArchived());
    }

    @Test
    void archive_whenAlreadyArchived_shouldBeIdempotent() {
        Session session = Session.create("标题", ProviderId.newId(), "gpt-4", "user-1");
        session.archive();
        int countBefore = session.getMessageCount();
        session.archive();
        assertTrue(session.isArchived());
        assertEquals(countBefore, session.getMessageCount());
    }

    @Test
    void delete_shouldSoftMarkDeleted() {
        Session session = Session.create("标题", ProviderId.newId(), "gpt-4", "user-1");
        session.delete();

        assertTrue(session.isDeleted());
        assertNotNull(session.getDeletedBy());
        assertNotNull(session.getDeletedAt());
    }

    @Test
    void addUserAndAssistantMessage_shouldTrackCount() {
        Session session = Session.create("标题", ProviderId.newId(), "gpt-4", "user-1");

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
        Session session = Session.create("标题", ProviderId.newId(), "gpt-4", "user-1");
        session.addUserMessage("m1");
        session.addUserMessage("m2");
        session.addUserMessage("m3");

        assertEquals(2, session.getRecentMessages(2).size());
        assertEquals(3, session.getRecentMessages(10).size());
    }

    @Test
    void create_blankTitle_shouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> Session.create("   ", ProviderId.newId(), "gpt-4", "user-1"));
    }

    @Test
    void create_blankUserId_shouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> Session.create("标题", ProviderId.newId(), "gpt-4", "   "));
    }

    @Test
    void sessionId_ofString_shouldParse() {
        SessionId id = SessionId.of("550e8400-e29b-41d4-a716-446655440000");
        assertEquals("550e8400-e29b-41d4-a716-446655440000", id.toString());
    }
}
