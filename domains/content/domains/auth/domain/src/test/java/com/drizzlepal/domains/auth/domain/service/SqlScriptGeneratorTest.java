package com.drizzlepal.domains.auth.domain.service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentity;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableMetadata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link SqlScriptGenerator} 单元测试：批次拆分、冲突子句与值序列化规则。
 */
class SqlScriptGeneratorTest {

    private static final TableIdentity TABLE = new TableIdentity("auth", "users");

    private static TableMetadata metadata(List<String> primaryKeys) {
        return new TableMetadata(TABLE, List.of("id", "username", "age"), primaryKeys, List.of());
    }

    @Test
    void shouldGenerateUpsertWithPrimaryKeyConflictClause() {
        TableMetadata metadata = metadata(List.of("id"));
        List<Object[]> rows = List.<Object[]>of(new Object[] {"u1", "alice", 18});
        TestIo.input("sql", SqlScriptGenerator.generateInsert(metadata, rows));
        String sql = SqlScriptGenerator.generateInsert(metadata, rows);
        TestIo.output("sql", sql);
        assertEquals(
            "INSERT INTO \"auth\".\"users\" (\"id\",\"username\",\"age\") VALUES ('u1','alice',18)"
                + " ON CONFLICT (\"id\") DO UPDATE SET \"username\"=EXCLUDED.\"username\", "
                + "\"age\"=EXCLUDED.\"age\";",
            sql);
    }

    @Test
    void shouldGenerateDoNothingWhenNoPrimaryKey() {
        TableMetadata metadata = metadata(List.of());
        List<Object[]> rows = List.<Object[]>of(new Object[] {"u1", "alice", 18});
        TestIo.input("sql", SqlScriptGenerator.generateInsert(metadata, rows));
        String sql = SqlScriptGenerator.generateInsert(metadata, rows);
        TestIo.output("sql", sql);
        assertTrue(sql.endsWith(" ON CONFLICT DO NOTHING;"), sql);
    }

    @Test
    void shouldBatchRowsIntoMultipleStatements() {
        TableMetadata metadata = metadata(List.of("id"));
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i <= SqlScriptGenerator.MAX_ROWS_PER_STATEMENT; i++) {
            rows.add(new Object[] {"u" + i, "name" + i, i});
        }
        List<String> statements = SqlScriptGenerator.generateInserts(metadata, rows);
        TestIo.input("rowCount", rows.size());
        TestIo.output("statementCount", statements.size());
        assertEquals(2, statements.size());
    }

    @Test
    void shouldReturnEmptyListWhenRowsIsEmpty() {
        TableMetadata metadata = metadata(List.of("id"));
        List<String> statements = SqlScriptGenerator.generateInserts(metadata, List.of());
        TestIo.input("rowCount", 0);
        TestIo.output("statementCount", statements.size());
        assertTrue(statements.isEmpty());
    }

    @Test
    void shouldEscapeSingleQuoteInStringLiteral() {
        TestIo.input("value", "O'Brien");
        String literal = SqlScriptGenerator.literal("O'Brien");
        TestIo.output("literal", literal);
        assertEquals("'O''Brien'", literal);
    }

    @Test
    void shouldUseEscapeStringWhenValueContainsBackslash() {
        TestIo.input("value", "a\\b'c");
        String literal = SqlScriptGenerator.literal("a\\b'c");
        TestIo.output("literal", literal);
        assertEquals("E'a\\\\b''c'", literal);
    }

    @Test
    void shouldSerializeNullAsKeyword() {
        TestIo.input("value", (Object) null);
        String literal = SqlScriptGenerator.literal(null);
        TestIo.output("literal", literal);
        assertEquals("NULL", literal);
    }

    @Test
    void shouldSerializeNumberAndBooleanAsRawLiteral() {
        TestIo.input("number", 42);
        TestIo.input("boolean", true);
        String number = SqlScriptGenerator.literal(42);
        String bool = SqlScriptGenerator.literal(true);
        TestIo.output("number", number);
        TestIo.output("boolean", bool);
        assertEquals("42", number);
        assertEquals("true", bool);
    }

    @Test
    void shouldSerializeByteArrayAsHexLiteral() {
        TestIo.input("hex", "0A FF");
        String literal = SqlScriptGenerator.literal(new byte[] {0x0A, (byte) 0xFF});
        TestIo.output("literal", literal);
        assertEquals("'\\x0aff'", literal);
    }

    @Test
    void shouldSerializeTimestampAsIsoText() {
        Timestamp timestamp = Timestamp.valueOf("2026-01-02 03:04:05");
        TestIo.input("timestamp", timestamp.toString());
        String literal = SqlScriptGenerator.literal(timestamp);
        TestIo.output("literal", literal);
        assertEquals("'2026-01-02T03:04:05'", literal);
    }

    @Test
    void shouldQuoteIdentifierAndEscapeDoubleQuote() {
        TestIo.input("identifier", "we\"ird");
        String quoted = SqlScriptGenerator.quoteIdentifier("we\"ird");
        TestIo.output("quoted", quoted);
        assertEquals("\"we\"\"ird\"", quoted);
    }

    @Test
    void shouldThrowWhenRowColumnCountMismatch() {
        TableMetadata metadata = metadata(List.of("id"));
        List<Object[]> rows = List.<Object[]>of(new Object[] {"u1"});
        TestIo.input("sql", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> SqlScriptGenerator.generateInsert(metadata, rows));
    }

    @Test
    void shouldThrowWhenMetadataColumnsIsEmpty() {
        TableMetadata empty = new TableMetadata(TABLE, List.of(), List.of("id"), List.of());
        TestIo.input("sql", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
            () -> SqlScriptGenerator.generateInsert(empty, List.<Object[]>of(new Object[] {"u1"})));
    }

}
