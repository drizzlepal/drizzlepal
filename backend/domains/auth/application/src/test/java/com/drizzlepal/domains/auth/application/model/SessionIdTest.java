package com.drizzlepal.domains.auth.application.model;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.*;

class SessionIdTest {

    @Test
    void createsWithValidValue() {
        SessionIdDomainValueObj id = new SessionIdDomainValueObj("session-123");
        TestIo.input("value", "session-123");
        TestIo.output("id", id.getValue());
        assertEquals("session-123", id.getValue());
    }

    @Test
    void rejectsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SessionIdDomainValueObj(null));
    }

    @Test
    void rejectsBlank() {
        TestIo.input("value", "  ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SessionIdDomainValueObj("  "));
    }

    @Test
    void equalsAndHashCode() {
        SessionIdDomainValueObj id1 = new SessionIdDomainValueObj("s1");
        SessionIdDomainValueObj id2 = new SessionIdDomainValueObj("s1");
        SessionIdDomainValueObj id3 = new SessionIdDomainValueObj("s2");
        TestIo.input("value", "s1");
        TestIo.output("equalsSame", id1.equals(id2));
        TestIo.output("sameHashCode", id1.hashCode() == id2.hashCode());
        TestIo.output("equalsDifferent", id1.equals(id3));
        TestIo.output("equalsNull", id1.equals(null));
        TestIo.output("equalsString", id1.equals("s1"));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertNotEquals(null, id1);
        assertNotEquals(id1, "s1");
    }

}
