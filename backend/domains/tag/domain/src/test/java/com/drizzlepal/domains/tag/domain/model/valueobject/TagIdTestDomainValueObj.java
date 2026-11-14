package com.drizzlepal.domains.tag.domain.model.valueobject;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TagIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructWhenValueIsValid() {
        TagIdDomainValueObj id = new TagIdDomainValueObj("tag-123");
        TestIo.input("value", "tag-123");
        TestIo.output("id", id.getValue());
        assertEquals("tag-123", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new TagIdDomainValueObj(null));
    }

    @Test
    void shouldThrowWhenValueIsBlank() {
        TestIo.input("value", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new TagIdDomainValueObj("   "));
    }

    @Test
    void shouldBeEqualToItself() {
        TagIdDomainValueObj id = new TagIdDomainValueObj("tag-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
    }

    @Test
    void shouldBeEqualWhenValueIsSame() {
        TagIdDomainValueObj id1 = new TagIdDomainValueObj("tag-123");
        TagIdDomainValueObj id2 = new TagIdDomainValueObj("tag-123");
        TestIo.input("value", "tag-123");
        TestIo.output("equals", id1.equals(id2));
        TestIo.output("sameHashCode", id1.hashCode() == id2.hashCode());
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValueIsDifferent() {
        TagIdDomainValueObj id1 = new TagIdDomainValueObj("tag-123");
        TagIdDomainValueObj id2 = new TagIdDomainValueObj("tag-456");
        TestIo.input("value1", id1.getValue());
        TestIo.input("value2", id2.getValue());
        TestIo.output("equals", id1.equals(id2));
        assertNotEquals(id1, id2);
    }

    @Test
    void shouldNotBeEqualWhenComparedToNull() {
        TagIdDomainValueObj id = new TagIdDomainValueObj("tag-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsNull", id.equals(null));
        assertFalse(id.equals(null));
    }

    @Test
    void shouldNotBeEqualWhenComparedToDifferentClass() {
        TagIdDomainValueObj id = new TagIdDomainValueObj("tag-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsString", id.equals("tag-123"));
        assertFalse(id.equals("tag-123"));
    }

}
