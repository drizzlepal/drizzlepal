package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class OperationAuditIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        OperationAuditIdDomainValueObj id = new OperationAuditIdDomainValueObj("op-1");
        TestIo.input("value", "op-1");
        TestIo.output("value", id.getValue());
        assertEquals("op-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new OperationAuditIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new OperationAuditIdDomainValueObj("  "));
    }

    @Test
    void shouldSupportEqualsAndHashCode() {
        OperationAuditIdDomainValueObj id1 = new OperationAuditIdDomainValueObj("o1");
        OperationAuditIdDomainValueObj id2 = new OperationAuditIdDomainValueObj("o1");
        OperationAuditIdDomainValueObj id3 = new OperationAuditIdDomainValueObj("o2");
        TestIo.input("value", "o1");
        TestIo.output("equalsSame", id1.equals(id2));
        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, id3);
        assertTrue(id1.equals(id1));
        assertFalse(id1.equals(null));
        assertFalse(id1.equals("x"));
    }

}
