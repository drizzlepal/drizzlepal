package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskEventIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        RiskEventIdDomainValueObj id = new RiskEventIdDomainValueObj("e-1");
        TestIo.input("value", "e-1");
        TestIo.output("value", id.getValue());
        assertEquals("e-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RiskEventIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RiskEventIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        RiskEventIdDomainValueObj id1 = new RiskEventIdDomainValueObj("e1");
        RiskEventIdDomainValueObj id2 = new RiskEventIdDomainValueObj("e1");
        RiskEventIdDomainValueObj id3 = new RiskEventIdDomainValueObj("e2");
        TestIo.input("value", "e1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("e1"));
    }

}
