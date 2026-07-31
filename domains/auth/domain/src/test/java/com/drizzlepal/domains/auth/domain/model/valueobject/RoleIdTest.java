package com.drizzlepal.domains.auth.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RoleIdTest {

    @Test
    void shouldConstructWhenValueIsValid() {
        RoleId id = new RoleId("role-123");
        TestIo.input("value", "role-123");
        TestIo.output("id", id.getValue());
        assertEquals("role-123", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RoleId(null));
    }

    @Test
    void shouldThrowWhenValueIsBlank() {
        TestIo.input("value", "  ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RoleId("  "));
    }

    @Test
    void shouldThrowWhenValueIsEmpty() {
        TestIo.input("value", "");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RoleId(""));
    }

    @Test
    void shouldBeEqualToItself() {
        RoleId id = new RoleId("role-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
    }

    @Test
    void shouldBeEqualWhenValueIsSame() {
        RoleId id1 = new RoleId("role-123");
        RoleId id2 = new RoleId("role-123");
        TestIo.input("value", "role-123");
        TestIo.output("equals", id1.equals(id2));
        TestIo.output("sameHashCode", id1.hashCode() == id2.hashCode());
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValueIsDifferent() {
        RoleId id1 = new RoleId("role-123");
        RoleId id2 = new RoleId("role-456");
        TestIo.input("value1", id1.getValue());
        TestIo.input("value2", id2.getValue());
        TestIo.output("equals", id1.equals(id2));
        assertNotEquals(id1, id2);
    }

    @Test
    void shouldNotBeEqualWhenComparedToNull() {
        RoleId id = new RoleId("role-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsNull", id.equals(null));
        assertFalse(id.equals(null));
    }

    @Test
    void shouldNotBeEqualWhenComparedToDifferentClass() {
        RoleId id = new RoleId("role-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsString", id.equals("role-123"));
        assertFalse(id.equals("role-123"));
    }

}
