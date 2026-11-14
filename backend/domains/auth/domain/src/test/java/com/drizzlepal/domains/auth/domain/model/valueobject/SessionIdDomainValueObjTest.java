package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SessionIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        SessionIdDomainValueObj id = new SessionIdDomainValueObj("session-1");
        TestIo.input("value", "session-1");
        TestIo.output("value", id.getValue());
        assertEquals("session-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SessionIdDomainValueObj(null));
        TestIo.input("value", " ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SessionIdDomainValueObj(" "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        SessionIdDomainValueObj id1 = new SessionIdDomainValueObj("s1");
        SessionIdDomainValueObj id2 = new SessionIdDomainValueObj("s1");
        SessionIdDomainValueObj id3 = new SessionIdDomainValueObj("s2");
        TestIo.input("value", "s1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("s1"));
    }

}
