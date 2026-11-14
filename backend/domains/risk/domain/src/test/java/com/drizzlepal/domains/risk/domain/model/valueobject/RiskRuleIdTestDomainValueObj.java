package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RiskRuleIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        RiskRuleIdDomainValueObj id = new RiskRuleIdDomainValueObj("r-1");
        TestIo.input("value", "r-1");
        TestIo.output("value", id.getValue());
        assertEquals("r-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RiskRuleIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RiskRuleIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        RiskRuleIdDomainValueObj id1 = new RiskRuleIdDomainValueObj("r1");
        RiskRuleIdDomainValueObj id2 = new RiskRuleIdDomainValueObj("r1");
        RiskRuleIdDomainValueObj id3 = new RiskRuleIdDomainValueObj("r2");
        TestIo.input("value", "r1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("r1"));
    }

}
