package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TableIdentityTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        TableIdentityDomainValueObj identity = new TableIdentityDomainValueObj("auth", "users");
        TestIo.input("schema", "auth");
        TestIo.input("table", "users");
        TestIo.output("key", identity.getKey());
        assertEquals("auth", identity.getSchema());
        assertEquals("users", identity.getTable());
        assertEquals("auth.users", identity.getKey());
    }

    @Test
    void shouldThrowWhenSchemaIsNullOrBlank() {
        TestIo.input("schema", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new TableIdentityDomainValueObj(null, "users"));
        TestIo.input("schema", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new TableIdentityDomainValueObj("  ", "users"));
    }

    @Test
    void shouldThrowWhenTableIsNullOrBlank() {
        TestIo.input("table", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new TableIdentityDomainValueObj("auth", null));
        TestIo.input("table", " ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new TableIdentityDomainValueObj("auth", " "));
    }

    @Test
    void shouldQuoteSchemaAndTable() {
        TableIdentityDomainValueObj identity = new TableIdentityDomainValueObj("a\"x", "t\"y");
        TestIo.input("schema", "a\"x");
        TestIo.output("quotedSchema", identity.quoteIdentifier(true));
        assertEquals("\"a\"\"x\"", identity.quoteIdentifier(true));
        TestIo.input("table", "t\"y");
        TestIo.output("quotedTable", identity.quoteIdentifier(false));
        assertEquals("\"t\"\"y\"", identity.quoteIdentifier(false));
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        TableIdentityDomainValueObj identity = new TableIdentityDomainValueObj("auth", "users");
        TableIdentityDomainValueObj same = new TableIdentityDomainValueObj("auth", "users");
        TableIdentityDomainValueObj diff = new TableIdentityDomainValueObj("auth", "roles");
        TestIo.input("identity", identity.getKey());
        TestIo.output("equalsSame", identity.equals(same));
        assertEquals(identity, same);
        assertEquals(identity.hashCode(), same.hashCode());
        assertNotEquals(identity, diff);
        assertTrue(identity.equals(identity));
        assertFalse(identity.equals(null));
        assertFalse(identity.equals("auth.users"));
        assertNotNull(identity.toString());
        assertTrue(identity.toString().contains("auth"));
    }

}
