package com.drizzlepal.commons.agent.session;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class FileSessionStoreTest {

    @TempDir
    Path tempDir;

    private FileSessionStore store;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        store = new FileSessionStore(tempDir, objectMapper);
    }

    @Test
    void saveAndLoad() throws IOException {
        Session session = new Session("test-session-1");
        session.setMetadata("agent", "test");
        session.append(new SessionEvent(SessionEvent.EventType.USER_MESSAGE, Map.of("content", "hello")));
        session.append(new SessionEvent(SessionEvent.EventType.ASSISTANT_MESSAGE, Map.of("content", "hi")));

        store.save(session);

        TestIo.input("sessionFileExists", Files.exists(tempDir.resolve("test-session-1.jsonl")));
        assertEquals(true, Files.exists(tempDir.resolve("test-session-1.jsonl")));

        Session loaded = store.load("test-session-1");
        TestIo.input("loadedSessionId", loaded.getId());
        assertNotNull(loaded);
        assertEquals("test-session-1", loaded.getId());
        assertEquals(2, loaded.size());
        TestIo.output("loadedEvents", loaded.size());
    }

    @Test
    void loadReturnsNullForMissing() {
        TestIo.input("sessionName", "nonexistent");
        Session loaded = store.load("nonexistent");
        assertNull(loaded);
        TestIo.output("loadedSession", "null");
    }

    @Test
    void listSessionIds() throws IOException {
        Session s1 = new Session("aaa");
        Session s2 = new Session("bbb");
        store.save(s1);
        store.save(s2);

        var ids = store.listSessionIds();
        TestIo.input("sessionCount", ids.size());
        assertEquals(2, ids.size());
        TestIo.output("sessionCount", ids.size());
    }

    @Test
    void appendEvent() throws IOException {
        Session session = new Session("append-test");
        session.append(new SessionEvent(SessionEvent.EventType.USER_MESSAGE, Map.of("content", "first")));
        store.save(session);

        store.append(session, new SessionEvent(SessionEvent.EventType.ASSISTANT_MESSAGE, Map.of("content", "second")));

        Session loaded = store.load("append-test");
        TestIo.input("loadedEvents", loaded.size());
        assertEquals(2, loaded.size());
        TestIo.output("loadedEvents", loaded.size());
    }
}
