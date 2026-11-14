package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskBlacklistIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        RiskBlacklistIdDomainValueObj id = new RiskBlacklistIdDomainValueObj("b-1");
        TestIo.input("value", "b-1");
        TestIo.output("value", id.getValue());
        assertEquals("b-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RiskBlacklistIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RiskBlacklistIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        RiskBlacklistIdDomainValueObj id1 = new RiskBlacklistIdDomainValueObj("b1");
        RiskBlacklistIdDomainValueObj id2 = new RiskBlacklistIdDomainValueObj("b1");
        RiskBlacklistIdDomainValueObj id3 = new RiskBlacklistIdDomainValueObj("b2");
        TestIo.input("value", "b1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("b1"));
    }

}
