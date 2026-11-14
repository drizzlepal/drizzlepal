package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AuthAuditIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        AuthAuditIdDomainValueObj id = new AuthAuditIdDomainValueObj("audit-1");
        TestIo.input("value", "audit-1");
        TestIo.output("value", id.getValue());
        assertEquals("audit-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new AuthAuditIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new AuthAuditIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        AuthAuditIdDomainValueObj id1 = new AuthAuditIdDomainValueObj("a1");
        AuthAuditIdDomainValueObj id2 = new AuthAuditIdDomainValueObj("a1");
        AuthAuditIdDomainValueObj id3 = new AuthAuditIdDomainValueObj("a2");
        TestIo.input("value", "a1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("x"));
    }

}
