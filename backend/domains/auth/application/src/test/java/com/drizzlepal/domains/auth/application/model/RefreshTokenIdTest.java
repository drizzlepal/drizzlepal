package com.drizzlepal.domains.auth.application.model;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenIdTest {

    @Test
    void createsWithValidValue() {
        RefreshTokenIdDomainValueObj id = new RefreshTokenIdDomainValueObj("rt-123");
        TestIo.input("value", "rt-123");
        TestIo.output("id", id.getValue());
        assertEquals("rt-123", id.getValue());
    }

    @Test
    void rejectsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RefreshTokenIdDomainValueObj(null));
    }

    @Test
    void rejectsBlank() {
        TestIo.input("value", "  ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RefreshTokenIdDomainValueObj("  "));
    }

    @Test
    void equalsAndHashCode() {
        RefreshTokenIdDomainValueObj id1 = new RefreshTokenIdDomainValueObj("rt1");
        RefreshTokenIdDomainValueObj id2 = new RefreshTokenIdDomainValueObj("rt1");
        RefreshTokenIdDomainValueObj id3 = new RefreshTokenIdDomainValueObj("rt2");
        TestIo.input("value", "rt1");
        TestIo.output("equalsSame", id1.equals(id2));
        TestIo.output("sameHashCode", id1.hashCode() == id2.hashCode());
        TestIo.output("equalsDifferent", id1.equals(id3));
        TestIo.output("equalsNull", id1.equals(null));
        TestIo.output("equalsString", id1.equals("rt1"));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertNotEquals(null, id1);
        assertNotEquals(id1, "rt1");
    }

}
