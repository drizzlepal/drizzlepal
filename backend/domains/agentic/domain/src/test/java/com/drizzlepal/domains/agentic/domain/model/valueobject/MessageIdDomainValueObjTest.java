package com.drizzlepal.domains.agentic.domain.model.valueobject;

import java.util.UUID;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class MessageIdDomainValueObjTest implements DomainValueObject {

    private static final UUID UUID_A = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

    @Test
    void shouldConstructAndReturnValue() {
        MessageIdDomainValueObj id = new MessageIdDomainValueObj(UUID_A);
        TestIo.input("value", UUID_A.toString());
        TestIo.output("value", id.getValue().toString());
        assertEquals(UUID_A, id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new MessageIdDomainValueObj(null));
    }

    @Test
    void shouldCreateNewRandomId() {
        MessageIdDomainValueObj first = MessageIdDomainValueObj.newId();
        MessageIdDomainValueObj second = MessageIdDomainValueObj.newId();
        TestIo.input("factory", "newId()");
        TestIo.output("distinctIds", first.getValue().equals(second.getValue()));
        assertNotEquals(first, second);
        assertNotNull(first.getValue());
    }

    @Test
    void shouldCreateFromUuidAndString() {
        MessageIdDomainValueObj fromUuid = MessageIdDomainValueObj.of(UUID_A);
        MessageIdDomainValueObj fromString = MessageIdDomainValueObj.of(UUID_A.toString());
        TestIo.input("uuid", UUID_A.toString());
        TestIo.output("sameValue", fromUuid.getValue().equals(fromString.getValue()));
        assertEquals(fromUuid, fromString);
        assertEquals(fromUuid.hashCode(), fromString.hashCode());
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        MessageIdDomainValueObj id1 = MessageIdDomainValueObj.of(UUID_A);
        MessageIdDomainValueObj id2 = MessageIdDomainValueObj.of(UUID_A);
        MessageIdDomainValueObj id3 = MessageIdDomainValueObj.of(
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
