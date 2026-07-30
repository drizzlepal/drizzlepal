package com.drizzlepal.domains.auth.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoleIdTest {

    @Test
    void shouldConstructWhenValueIsValid() {
        RoleId id = new RoleId("role-123");
        assertEquals("role-123", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        assertThrows(IllegalArgumentException.class, () -> new RoleId(null));
    }

    @Test
    void shouldThrowWhenValueIsBlank() {
        assertThrows(IllegalArgumentException.class, () -> new RoleId("  "));
    }

    @Test
    void shouldThrowWhenValueIsEmpty() {
        assertThrows(IllegalArgumentException.class, () -> new RoleId(""));
    }

    @Test
    void shouldBeEqualToItself() {
        RoleId id = new RoleId("role-123");
        assertTrue(id.equals(id));
    }

    @Test
    void shouldBeEqualWhenValueIsSame() {
        RoleId id1 = new RoleId("role-123");
        RoleId id2 = new RoleId("role-123");
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValueIsDifferent() {
        RoleId id1 = new RoleId("role-123");
        RoleId id2 = new RoleId("role-456");
        assertNotEquals(id1, id2);
    }

    @Test
    void shouldNotBeEqualWhenComparedToNull() {
        RoleId id = new RoleId("role-123");
        assertFalse(id.equals(null));
    }

    @Test
    void shouldNotBeEqualWhenComparedToDifferentClass() {
        RoleId id = new RoleId("role-123");
        assertFalse(id.equals("role-123"));
    }

}
