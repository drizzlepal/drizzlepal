package com.drizzlepal.commons.agent.session;

import com.drizzlepal.commons.test.TestIo;

import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionTest {

    @Test
    void createNewSession() {
        Session session = new Session();
        TestIo.input("sessionId", session.getId());
        assertNotNull(session.getId());
        assertTrue(session.isEmpty());
        assertEquals(0, session.size());
        TestIo.output("isEmpty", session.isEmpty());
    }

    @Test
    void appendEvents() {
        Session session = new Session();
        session.append(new SessionEvent(SessionEvent.EventType.USER_MESSAGE, Map.of("content", "hello")));
        session.append(new SessionEvent(SessionEvent.EventType.ASSISTANT_MESSAGE, Map.of("content", "hi there")));

        TestIo.input("eventCount", session.size());
        assertEquals(2, session.size());
        assertFalse(session.isEmpty());
        TestIo.output("eventCount", session.size());
    }

    @Test
    void getEventsByType() {
        Session session = new Session();
        session.append(new SessionEvent(SessionEvent.EventType.USER_MESSAGE, Map.of("content", "msg1")));
        session.append(new SessionEvent(SessionEvent.EventType.ASSISTANT_MESSAGE, Map.of("content", "msg2")));
        session.append(new SessionEvent(SessionEvent.EventType.USER_MESSAGE, Map.of("content", "msg3")));

        var userMessages = session.getEventsByType(SessionEvent.EventType.USER_MESSAGE);
        TestIo.input("userMessageCount", userMessages.size());
        assertEquals(2, userMessages.size());
        TestIo.output("userMessageCount", userMessages.size());
    }

    @Test
    void getRecentEvents() {
        Session session = new Session();
        for (int i = 0; i < 10; i++) {
            session.append(new SessionEvent(SessionEvent.EventType.USER_MESSAGE, Map.of("content", "msg" + i)));
        }

        var recent = session.getRecentEvents(3);
        TestIo.input("recentSize", recent.size());
        assertEquals(3, recent.size());
        assertEquals("msg9", ((java.util.Map<?, ?>) recent.get(2).getData()).get("content"));
        TestIo.output("recentSize", recent.size());
    }

    @Test
    void metadata() {
        Session session = new Session();
        session.setMetadata("userId", "u123");
        session.setMetadata("agentName", "test-agent");

        TestIo.input("userId", session.getMetadata().get("userId"));
        assertEquals("u123", session.getMetadata().get("userId"));
        assertEquals("test-agent", session.getMetadata().get("agentName"));
        TestIo.output("userId", session.getMetadata().get("userId"));
    }

    @Test
    void createWithId() {
        Session session = new Session("custom-id");
        TestIo.input("sessionId", session.getId());
        assertEquals("custom-id", session.getId());
        TestIo.output("sessionId", session.getId());
    }
}
