package com.drizzlepal.domains.tag.domain.model.valueobject;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TagAliasTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldTrimValueOnConstruction() {
        TagAliasDomainValueObj alias = new TagAliasDomainValueObj("  Java  ");
        TestIo.input("value", "  Java  ");
        TestIo.output("value", alias.getValue());
        assertEquals("Java", alias.getValue());
        assertTrue(alias.isPresent());
    }

    @Test
    void shouldKeepNullValueWhenConstructedWithNull() {
        TestIo.input("value", (Object) null);
        TagAliasDomainValueObj alias = new TagAliasDomainValueObj(null);
        TestIo.output("value", (Object) alias.getValue());
        assertNull(alias.getValue());
        assertFalse(alias.isPresent());
    }

    @Test
    void shouldNotBePresentWhenValueIsBlank() {
        TestIo.input("value", "   ");
        TagAliasDomainValueObj alias = new TagAliasDomainValueObj("   ");
        TestIo.output("isPresent", alias.isPresent());
        assertFalse(alias.isPresent());
    }

    @Test
    void shouldBeEqualToItself() {
        TagAliasDomainValueObj alias = new TagAliasDomainValueObj("Java");
        TestIo.input("value", "Java");
        TestIo.output("equalsSelf", alias.equals(alias));
        assertTrue(alias.equals(alias));
    }

    @Test
    void shouldBeEqualWhenTrimmedValueIsSame() {
        TagAliasDomainValueObj alias1 = new TagAliasDomainValueObj("  Java  ");
        TagAliasDomainValueObj alias2 = new TagAliasDomainValueObj("Java");
        TestIo.input("value1", "  Java  ");
        TestIo.input("value2", "Java");
        TestIo.output("equals", alias1.equals(alias2));
        TestIo.output("sameHashCode", alias1.hashCode() == alias2.hashCode());
        assertEquals(alias1, alias2);
        assertEquals(alias1.hashCode(), alias2.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValueIsDifferent() {
        TagAliasDomainValueObj alias1 = new TagAliasDomainValueObj("Java");
        TagAliasDomainValueObj alias2 = new TagAliasDomainValueObj("J2SE");
        TestIo.input("value1", "Java");
        TestIo.input("value2", "J2SE");
        TestIo.output("equals", alias1.equals(alias2));
        assertNotEquals(alias1, alias2);
    }

    @Test
    void shouldNotBeEqualWhenComparedToNull() {
        TagAliasDomainValueObj alias = new TagAliasDomainValueObj("Java");
        TestIo.input("value", "Java");
        TestIo.output("equalsNull", alias.equals(null));
        assertFalse(alias.equals(null));
    }

    @Test
    void shouldNotBeEqualWhenComparedToDifferentClass() {
        TagAliasDomainValueObj alias = new TagAliasDomainValueObj("Java");
        TestIo.input("value", "Java");
        TestIo.output("equalsString", alias.equals("Java"));
        assertFalse(alias.equals("Java"));
    }

    @Test
    void shouldRenderValueInToString() {
        TagAliasDomainValueObj alias = new TagAliasDomainValueObj("Java");
        TestIo.input("value", "Java");
        TestIo.output("toString", alias.toString());
        assertEquals("Java", alias.toString());
    }

}
