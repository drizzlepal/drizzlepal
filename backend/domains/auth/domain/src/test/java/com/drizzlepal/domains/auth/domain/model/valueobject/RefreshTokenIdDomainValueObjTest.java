package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        RefreshTokenIdDomainValueObj id = new RefreshTokenIdDomainValueObj("rt-1");
        TestIo.input("value", "rt-1");
        TestIo.output("value", id.getValue());
        assertEquals("rt-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RefreshTokenIdDomainValueObj(null));
        TestIo.input("value", " ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RefreshTokenIdDomainValueObj(" "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        RefreshTokenIdDomainValueObj id1 = new RefreshTokenIdDomainValueObj("rt1");
        RefreshTokenIdDomainValueObj id2 = new RefreshTokenIdDomainValueObj("rt1");
        RefreshTokenIdDomainValueObj id3 = new RefreshTokenIdDomainValueObj("rt2");
        TestIo.input("value", "rt1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("rt1"));
    }

}
