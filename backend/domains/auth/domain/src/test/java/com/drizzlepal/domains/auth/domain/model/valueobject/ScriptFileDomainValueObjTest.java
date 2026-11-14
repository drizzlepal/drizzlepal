package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ScriptFileDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        ScriptFileDomainValueObj file = new ScriptFileDomainValueObj("schema/users.sql",
                List.of("INSERT INTO users VALUES (1);", "INSERT INTO users VALUES (2);"));
        TestIo.input("name", "schema/users.sql");
        TestIo.output("statementCount", file.getStatements().size());
        assertEquals("schema/users.sql", file.getName());
        assertEquals(2, file.getStatements().size());
    }

    @Test
    void shouldDefaultNullStatementsToEmptyList() {
        ScriptFileDomainValueObj file = new ScriptFileDomainValueObj("empty.sql", null);
        TestIo.input("statements", "null");
        TestIo.output("statementCount", file.getStatements().size());
        assertEquals(List.of(), file.getStatements());
    }

    @Test
    void shouldThrowWhenNameIsNullOrBlank() {
        TestIo.input("name", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ScriptFileDomainValueObj(null, List.of()));
        TestIo.input("name", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ScriptFileDomainValueObj("  ", List.of()));
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        ScriptFileDomainValueObj file = new ScriptFileDomainValueObj("a.sql", List.of("SQL1"));
        ScriptFileDomainValueObj same = new ScriptFileDomainValueObj("a.sql", List.of("SQL1"));
        ScriptFileDomainValueObj diffName = new ScriptFileDomainValueObj("b.sql", List.of("SQL1"));
        ScriptFileDomainValueObj diffStatements = new ScriptFileDomainValueObj("a.sql", List.of("SQL2"));
        TestIo.input("name", "a.sql");
        TestIo.output("equalsSame", file.equals(same));
        assertEquals(file, same);
        assertEquals(file.hashCode(), same.hashCode());
        assertNotEquals(file, diffName);
        assertNotEquals(file, diffStatements);
        assertTrue(file.equals(file));
        assertFalse(file.equals(null));
        assertFalse(file.equals("x"));
        assertNotNull(file.toString());
    }

}
