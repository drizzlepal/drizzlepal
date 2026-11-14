package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RuntimeLogIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        RuntimeLogIdDomainValueObj id = new RuntimeLogIdDomainValueObj(7L);
        TestIo.input("value", 7L);
        TestIo.output("value", id.getValue());
        assertEquals(7L, id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RuntimeLogIdDomainValueObj(null));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        RuntimeLogIdDomainValueObj id1 = new RuntimeLogIdDomainValueObj(1L);
        RuntimeLogIdDomainValueObj id2 = new RuntimeLogIdDomainValueObj(1L);
        RuntimeLogIdDomainValueObj id3 = new RuntimeLogIdDomainValueObj(2L);
        TestIo.input("value", 1L);
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("x"));
    }

}
