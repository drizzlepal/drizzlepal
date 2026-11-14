package com.drizzlepal.domains.medgo.shift.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DoctorShiftIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        DoctorShiftIdDomainValueObj id = new DoctorShiftIdDomainValueObj("shift-1");
        TestIo.input("value", "shift-1");
        TestIo.output("value", id.getValue());
        assertEquals("shift-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DoctorShiftIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DoctorShiftIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        DoctorShiftIdDomainValueObj id1 = new DoctorShiftIdDomainValueObj("s1");
        DoctorShiftIdDomainValueObj id2 = new DoctorShiftIdDomainValueObj("s1");
        DoctorShiftIdDomainValueObj id3 = new DoctorShiftIdDomainValueObj("s2");
        TestIo.input("value", "s1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("x"));
    }

}
