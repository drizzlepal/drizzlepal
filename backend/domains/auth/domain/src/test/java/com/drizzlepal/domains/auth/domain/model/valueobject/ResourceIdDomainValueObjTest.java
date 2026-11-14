package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResourceIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        ResourceIdDomainValueObj id = new ResourceIdDomainValueObj("api.admin.users.page");
        TestIo.input("value", "api.admin.users.page");
        TestIo.output("value", id.getValue());
        assertEquals("api.admin.users.page", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ResourceIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ResourceIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        ResourceIdDomainValueObj id1 = new ResourceIdDomainValueObj("r1");
        ResourceIdDomainValueObj id2 = new ResourceIdDomainValueObj("r1");
        ResourceIdDomainValueObj id3 = new ResourceIdDomainValueObj("r2");
        TestIo.input("value", "r1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("r1"));
    }

}
