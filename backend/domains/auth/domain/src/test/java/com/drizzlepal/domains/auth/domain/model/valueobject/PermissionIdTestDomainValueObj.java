package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PermissionIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        PermissionIdDomainValueObj id = new PermissionIdDomainValueObj("p-1");
        TestIo.input("value", "p-1");
        TestIo.output("value", id.getValue());
        assertEquals("p-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new PermissionIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new PermissionIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        PermissionIdDomainValueObj id1 = new PermissionIdDomainValueObj("p1");
        PermissionIdDomainValueObj id2 = new PermissionIdDomainValueObj("p1");
        PermissionIdDomainValueObj id3 = new PermissionIdDomainValueObj("p2");
        TestIo.input("value", "p1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("p1"));
    }

}
