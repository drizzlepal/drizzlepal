package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskWhitelistIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        RiskWhitelistIdDomainValueObj id = new RiskWhitelistIdDomainValueObj("w-1");
        TestIo.input("value", "w-1");
        TestIo.output("value", id.getValue());
        assertEquals("w-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RiskWhitelistIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RiskWhitelistIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        RiskWhitelistIdDomainValueObj id1 = new RiskWhitelistIdDomainValueObj("w1");
        RiskWhitelistIdDomainValueObj id2 = new RiskWhitelistIdDomainValueObj("w1");
        RiskWhitelistIdDomainValueObj id3 = new RiskWhitelistIdDomainValueObj("w2");
        TestIo.input("value", "w1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("w1"));
    }

}
