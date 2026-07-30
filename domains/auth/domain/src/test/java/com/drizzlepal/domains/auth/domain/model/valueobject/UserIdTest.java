package com.drizzlepal.domains.auth.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserIdTest {

    @Test
    void shouldConstructWhenValueIsValid() {
        UserId id = new UserId("user-123");
        assertEquals("user-123", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        assertThrows(IllegalArgumentException.class, () -> new UserId(null));
    }

    @Test
    void shouldThrowWhenValueIsBlank() {
        assertThrows(IllegalArgumentException.class, () -> new UserId("  "));
    }

    @Test
    void shouldThrowWhenValueIsEmpty() {
        assertThrows(IllegalArgumentException.class, () -> new UserId(""));
    }

    @Test
    void shouldBeEqualToItself() {
        UserId id = new UserId("user-123");
        assertTrue(id.equals(id));
    }

    @Test
    void shouldBeEqualWhenValueIsSame() {
        UserId id1 = new UserId("user-123");
        UserId id2 = new UserId("user-123");
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValueIsDifferent() {
        UserId id1 = new UserId("user-123");
        UserId id2 = new UserId("user-456");
        assertNotEquals(id1, id2);
    }

    @Test
    void shouldNotBeEqualWhenComparedToNull() {
        UserId id = new UserId("user-123");
        assertFalse(id.equals(null));
    }

    @Test
    void shouldNotBeEqualWhenComparedToDifferentClass() {
        UserId id = new UserId("user-123");
        assertFalse(id.equals("user-123"));
    }

}
