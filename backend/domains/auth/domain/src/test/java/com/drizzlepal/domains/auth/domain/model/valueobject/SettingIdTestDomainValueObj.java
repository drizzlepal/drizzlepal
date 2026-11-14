package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SettingIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndTrimValue() {
        SettingIdDomainValueObj id = new SettingIdDomainValueObj("  setting-1  ");
        TestIo.input("value", "  setting-1  ");
        TestIo.output("value", id.getValue());
        assertEquals("setting-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SettingIdDomainValueObj(null));
        TestIo.input("value", " ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SettingIdDomainValueObj(" "));
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        SettingIdDomainValueObj id1 = new SettingIdDomainValueObj("s1");
        SettingIdDomainValueObj id2 = new SettingIdDomainValueObj("s1");
        SettingIdDomainValueObj id3 = new SettingIdDomainValueObj("s2");
        TestIo.input("value", "s1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("s1"));
        assertEquals("s1", id1.toString());
    }

}
