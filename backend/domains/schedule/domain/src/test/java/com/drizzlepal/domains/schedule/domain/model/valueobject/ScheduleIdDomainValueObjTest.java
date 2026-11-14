package com.drizzlepal.domains.schedule.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        ScheduleIdDomainValueObj id = new ScheduleIdDomainValueObj("s-1");
        TestIo.input("value", "s-1");
        TestIo.output("value", id.getValue());
        assertEquals("s-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ScheduleIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ScheduleIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        ScheduleIdDomainValueObj id1 = new ScheduleIdDomainValueObj("s1");
        ScheduleIdDomainValueObj id2 = new ScheduleIdDomainValueObj("s1");
        ScheduleIdDomainValueObj id3 = new ScheduleIdDomainValueObj("s2");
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
