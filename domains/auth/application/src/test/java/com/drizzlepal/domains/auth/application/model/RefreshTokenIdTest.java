package com.drizzlepal.domains.auth.application.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenIdTest {

    @Test
    void createsWithValidValue() {
        RefreshTokenId id = new RefreshTokenId("rt-123");
        assertEquals("rt-123", id.getValue());
    }

    @Test
    void rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new RefreshTokenId(null));
    }

    @Test
    void rejectsBlank() {
        assertThrows(IllegalArgumentException.class, () -> new RefreshTokenId("  "));
    }

    @Test
    void equalsAndHashCode() {
        RefreshTokenId id1 = new RefreshTokenId("rt1");
        RefreshTokenId id2 = new RefreshTokenId("rt1");
        RefreshTokenId id3 = new RefreshTokenId("rt2");
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertNotEquals(null, id1);
        assertNotEquals(id1, "rt1");
    }

}
