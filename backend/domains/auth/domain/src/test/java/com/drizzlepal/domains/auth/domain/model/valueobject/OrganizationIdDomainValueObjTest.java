package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class OrganizationIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        OrganizationIdDomainValueObj id = new OrganizationIdDomainValueObj("org-1");
        TestIo.input("value", "org-1");
        TestIo.output("value", id.getValue());
        assertEquals("org-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new OrganizationIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new OrganizationIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        OrganizationIdDomainValueObj id1 = new OrganizationIdDomainValueObj("org1");
        OrganizationIdDomainValueObj id2 = new OrganizationIdDomainValueObj("org1");
        OrganizationIdDomainValueObj id3 = new OrganizationIdDomainValueObj("org2");
        TestIo.input("value", "org1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("org1"));
    }

}
