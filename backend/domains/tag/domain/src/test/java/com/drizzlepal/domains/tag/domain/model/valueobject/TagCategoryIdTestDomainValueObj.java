package com.drizzlepal.domains.tag.domain.model.valueobject;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TagCategoryIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructWhenValueIsValid() {
        TagCategoryIdDomainValueObj id = new TagCategoryIdDomainValueObj("cat-123");
        TestIo.input("value", "cat-123");
        TestIo.output("id", id.getValue());
        assertEquals("cat-123", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new TagCategoryIdDomainValueObj(null));
    }

    @Test
    void shouldThrowWhenValueIsBlank() {
        TestIo.input("value", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new TagCategoryIdDomainValueObj("   "));
    }

    @Test
    void shouldBeEqualToItself() {
        TagCategoryIdDomainValueObj id = new TagCategoryIdDomainValueObj("cat-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
    }

    @Test
    void shouldBeEqualWhenValueIsSame() {
        TagCategoryIdDomainValueObj id1 = new TagCategoryIdDomainValueObj("cat-123");
        TagCategoryIdDomainValueObj id2 = new TagCategoryIdDomainValueObj("cat-123");
        TestIo.input("value", "cat-123");
        TestIo.output("equals", id1.equals(id2));
        TestIo.output("sameHashCode", id1.hashCode() == id2.hashCode());
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValueIsDifferent() {
        TagCategoryIdDomainValueObj id1 = new TagCategoryIdDomainValueObj("cat-123");
        TagCategoryIdDomainValueObj id2 = new TagCategoryIdDomainValueObj("cat-456");
        TestIo.input("value1", id1.getValue());
        TestIo.input("value2", id2.getValue());
        TestIo.output("equals", id1.equals(id2));
        assertNotEquals(id1, id2);
    }

    @Test
    void shouldNotBeEqualWhenComparedToNull() {
        TagCategoryIdDomainValueObj id = new TagCategoryIdDomainValueObj("cat-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsNull", id.equals(null));
        assertFalse(id.equals(null));
    }

    @Test
    void shouldNotBeEqualWhenComparedToDifferentClass() {
        TagCategoryIdDomainValueObj id = new TagCategoryIdDomainValueObj("cat-123");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsString", id.equals("cat-123"));
        assertFalse(id.equals("cat-123"));
    }

}
