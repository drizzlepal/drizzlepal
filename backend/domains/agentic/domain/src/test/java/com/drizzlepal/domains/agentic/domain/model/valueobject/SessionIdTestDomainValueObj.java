package com.drizzlepal.domains.agentic.domain.model.valueobject;

import java.util.UUID;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SessionIdTestDomainValueObj implements DomainValueObject {

    private static final UUID UUID_A = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

    @Test
    void shouldConstructAndReturnValue() {
        SessionIdDomainValueObj id = new SessionIdDomainValueObj(UUID_A);
        TestIo.input("value", UUID_A.toString());
        TestIo.output("value", id.getValue().toString());
        assertEquals(UUID_A, id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SessionIdDomainValueObj(null));
    }

    @Test
    void shouldCreateNewRandomId() {
        SessionIdDomainValueObj first = SessionIdDomainValueObj.newId();
        SessionIdDomainValueObj second = SessionIdDomainValueObj.newId();
        TestIo.input("factory", "newId()");
        TestIo.output("distinctIds", first.getValue().equals(second.getValue()));
        assertNotEquals(first, second);
    }

    @Test
    void shouldCreateFromUuidAndStringAndSupportToString() {
        SessionIdDomainValueObj fromUuid = SessionIdDomainValueObj.of(UUID_A);
        SessionIdDomainValueObj fromString = SessionIdDomainValueObj.of(UUID_A.toString());
        TestIo.input("uuid", UUID_A.toString());
        TestIo.output("toString", fromUuid.toString());
        assertEquals(fromUuid, fromString);
        assertEquals(fromUuid.hashCode(), fromString.hashCode());
        assertEquals(UUID_A.toString(), fromUuid.toString());
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        SessionIdDomainValueObj id1 = SessionIdDomainValueObj.of(UUID_A);
        SessionIdDomainValueObj id2 = SessionIdDomainValueObj.of(UUID_A);
        SessionIdDomainValueObj id3 = SessionIdDomainValueObj.of(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440001"));
        TestIo.input("uuid", UUID_A.toString());
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals(UUID_A.toString()));
    }

}
