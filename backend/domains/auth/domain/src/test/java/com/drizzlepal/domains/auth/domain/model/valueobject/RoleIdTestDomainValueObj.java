package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RoleIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructWhenValueIsValid() {
        RoleIdDomainValueObj id = new RoleIdDomainValueObj("role-123");
        TestIo.input("value", "role-123");
        TestIo.output("id", id.getValue());
        assertEquals("role-123", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RoleIdDomainValueObj(null));
    }

    @Test
    void shouldThrowWhenValueIsBlank() {
        TestIo.input("value", "  ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RoleIdDomainValueObj("  "));
    }

    @Test
    void shouldThrowWhenValueIsEmpty() {
        TestIo.input("value", "");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new RoleIdDomainValueObj(""));
    }

    @Test
    void shouldBeEqualToItself() {
        RoleIdDomainValueObj id = new RoleIdDomainValueObj("role-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
    }

    @Test
    void shouldBeEqualWhenValueIsSame() {
        RoleIdDomainValueObj id1 = new RoleIdDomainValueObj("role-123");
        RoleIdDomainValueObj id2 = new RoleIdDomainValueObj("role-123");
        TestIo.input("value", "role-123");
        TestIo.output("equals", id1.equals(id2));
        TestIo.output("sameHashCode", id1.hashCode() == id2.hashCode());
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValueIsDifferent() {
        RoleIdDomainValueObj id1 = new RoleIdDomainValueObj("role-123");
        RoleIdDomainValueObj id2 = new RoleIdDomainValueObj("role-456");
        TestIo.input("value1", id1.getValue());
        TestIo.input("value2", id2.getValue());
        TestIo.output("equals", id1.equals(id2));
        assertNotEquals(id1, id2);
    }

    @Test
    void shouldNotBeEqualWhenComparedToNull() {
        RoleIdDomainValueObj id = new RoleIdDomainValueObj("role-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsNull", id.equals(null));
        assertFalse(id.equals(null));
    }

    @Test
    void shouldNotBeEqualWhenComparedToDifferentClass() {
        RoleIdDomainValueObj id = new RoleIdDomainValueObj("role-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsString", id.equals("role-123"));
        assertFalse(id.equals("role-123"));
    }

}
