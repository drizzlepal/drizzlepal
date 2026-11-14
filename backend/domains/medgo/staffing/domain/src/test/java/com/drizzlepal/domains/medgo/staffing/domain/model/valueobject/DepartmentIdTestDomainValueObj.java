package com.drizzlepal.domains.medgo.staffing.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        DepartmentIdDomainValueObj id = new DepartmentIdDomainValueObj("dept-1");
        TestIo.input("value", "dept-1");
        TestIo.output("value", id.getValue());
        assertEquals("dept-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DepartmentIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DepartmentIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        DepartmentIdDomainValueObj id1 = new DepartmentIdDomainValueObj("d1");
        DepartmentIdDomainValueObj id2 = new DepartmentIdDomainValueObj("d1");
        DepartmentIdDomainValueObj id3 = new DepartmentIdDomainValueObj("d2");
        TestIo.input("value", "d1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("x"));
    }

}
