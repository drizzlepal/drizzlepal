package com.drizzlepal.domains.port.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PortIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        PortIdDomainValueObj id = new PortIdDomainValueObj("port-1");
        TestIo.input("value", "port-1");
        TestIo.output("value", id.getValue());
        assertEquals("port-1", id.getValue());
        assertEquals("port-1", id.toString());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new PortIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new PortIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportOfFactoryAndEquals() {
        PortIdDomainValueObj id1 = PortIdDomainValueObj.of("port-1");
        PortIdDomainValueObj id2 = PortIdDomainValueObj.of("port-1");
        PortIdDomainValueObj id3 = PortIdDomainValueObj.of("port-2");
        TestIo.input("value", "port-1");
        TestIo.output("equalsSame", id1.equals(id1));
        assertTrue(id1.equals(id1));
        assertEquals(id1.hashCode(), id1.hashCode());
        assertNotEquals(id1, id3);
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("x"));
    }

}
