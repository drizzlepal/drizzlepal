package com.drizzlepal.domains.auth.application.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SessionIdTest {

    @Test
    void createsWithValidValue() {
        SessionId id = new SessionId("session-123");
        assertEquals("session-123", id.getValue());
    }

    @Test
    void rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new SessionId(null));
    }

    @Test
    void rejectsBlank() {
        assertThrows(IllegalArgumentException.class, () -> new SessionId("  "));
    }

    @Test
    void equalsAndHashCode() {
        SessionId id1 = new SessionId("s1");
        SessionId id2 = new SessionId("s1");
        SessionId id3 = new SessionId("s2");
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertNotEquals(null, id1);
        assertNotEquals(id1, "s1");
    }

}
