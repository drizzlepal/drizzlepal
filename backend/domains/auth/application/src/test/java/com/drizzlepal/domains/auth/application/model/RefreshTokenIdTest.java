package com.drizzlepal.domains.auth.application.model;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenId;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenIdTest {

    @Test
    void createsWithValidValue() {
        RefreshTokenId id = new RefreshTokenId("rt-123");
        TestIo.input("value", "rt-123");
        TestIo.output("id", id.getValue());
        assertEquals("rt-123", id.getValue());
    }

    @Test
    void rejectsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RefreshTokenId(null));
    }

    @Test
    void rejectsBlank() {
        TestIo.input("value", "  ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RefreshTokenId("  "));
    }

    @Test
    void equalsAndHashCode() {
        RefreshTokenId id1 = new RefreshTokenId("rt1");
        RefreshTokenId id2 = new RefreshTokenId("rt1");
        RefreshTokenId id3 = new RefreshTokenId("rt2");
        TestIo.input("value", "rt1");
        TestIo.output("equalsSame", id1.equals(id2));
        TestIo.output("sameHashCode", id1.hashCode() == id2.hashCode());
        TestIo.output("equalsDifferent", id1.equals(id3));
        TestIo.output("equalsNull", id1.equals(null));
        TestIo.output("equalsString", id1.equals("rt1"));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertNotEquals(null, id1);
        assertNotEquals(id1, "rt1");
    }

}
