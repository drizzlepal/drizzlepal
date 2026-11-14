package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SettingCodeDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndTrimValue() {
        SettingCodeDomainValueObj code = new SettingCodeDomainValueObj("  theme.color  ");
        TestIo.input("value", "  theme.color  ");
        TestIo.output("value", code.getValue());
        assertEquals("theme.color", code.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SettingCodeDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SettingCodeDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        SettingCodeDomainValueObj c1 = new SettingCodeDomainValueObj("c1");
        SettingCodeDomainValueObj c2 = new SettingCodeDomainValueObj("c1");
        SettingCodeDomainValueObj c3 = new SettingCodeDomainValueObj("c2");
        TestIo.input("value", "c1");
        TestIo.output("equalsSame", c1.equals(c2));
        assertEquals(c1, c2);
        assertEquals(c1.hashCode(), c2.hashCode());
        assertNotEquals(c1, c3);
        assertTrue(c1.equals(c1));
        assertFalse(c1.equals(null));
        assertFalse(c1.equals("c1"));
        assertEquals("c1", c1.toString());
    }

}
