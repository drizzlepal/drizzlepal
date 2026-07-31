package com.drizzlepal.domains.auth.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class UserIdTest {

    @Test
    void shouldConstructWhenValueIsValid() {
        UserId id = new UserId("user-123");
        TestIo.input("value", "user-123");
        TestIo.output("id", id.getValue());
        assertEquals("user-123", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new UserId(null));
    }

    @Test
    void shouldThrowWhenValueIsBlank() {
        TestIo.input("value", "  ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new UserId("  "));
    }

    @Test
    void shouldThrowWhenValueIsEmpty() {
        TestIo.input("value", "");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new UserId(""));
    }

    @Test
    void shouldBeEqualToItself() {
        UserId id = new UserId("user-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
    }

    @Test
    void shouldBeEqualWhenValueIsSame() {
        UserId id1 = new UserId("user-123");
        UserId id2 = new UserId("user-123");
        TestIo.input("value", "user-123");
        TestIo.output("equals", id1.equals(id2));
        TestIo.output("sameHashCode", id1.hashCode() == id2.hashCode());
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValueIsDifferent() {
        UserId id1 = new UserId("user-123");
        UserId id2 = new UserId("user-456");
        TestIo.input("value1", id1.getValue());
        TestIo.input("value2", id2.getValue());
        TestIo.output("equals", id1.equals(id2));
        assertNotEquals(id1, id2);
    }

    @Test
    void shouldNotBeEqualWhenComparedToNull() {
        UserId id = new UserId("user-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsNull", id.equals(null));
        assertFalse(id.equals(null));
    }

    @Test
    void shouldNotBeEqualWhenComparedToDifferentClass() {
        UserId id = new UserId("user-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsString", id.equals("user-123"));
        assertFalse(id.equals("user-123"));
    }

}
