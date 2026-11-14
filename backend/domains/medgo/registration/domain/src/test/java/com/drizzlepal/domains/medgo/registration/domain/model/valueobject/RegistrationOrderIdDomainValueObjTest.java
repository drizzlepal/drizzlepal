package com.drizzlepal.domains.medgo.registration.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationOrderIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        RegistrationOrderIdDomainValueObj id = new RegistrationOrderIdDomainValueObj("order-1");
        TestIo.input("value", "order-1");
        TestIo.output("value", id.getValue());
        assertEquals("order-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RegistrationOrderIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RegistrationOrderIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        RegistrationOrderIdDomainValueObj id1 = new RegistrationOrderIdDomainValueObj("o1");
        RegistrationOrderIdDomainValueObj id2 = new RegistrationOrderIdDomainValueObj("o1");
        RegistrationOrderIdDomainValueObj id3 = new RegistrationOrderIdDomainValueObj("o2");
        TestIo.input("value", "o1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("x"));
    }

}
