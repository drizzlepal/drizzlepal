package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TableMetadataTestDomainValueObj implements DomainValueObject {

    private TableIdentityDomainValueObj table(String schema, String name) {
        return new TableIdentityDomainValueObj(schema, name);
    }

    private TableMetadataDomainValueObj metadata(List<String> columns, List<String> pk,
            List<TableIdentityDomainValueObj> referenced) {
        return new TableMetadataDomainValueObj(table("auth", "users"), columns, pk, referenced);
    }

    @Test
    void shouldConstructAndReturnGetters() {
        TableMetadataDomainValueObj meta = metadata(List.of("id", "name"), List.of("id"),
                List.of(table("auth", "roles")));
        TestIo.input("table", meta.getTable().getKey());
        TestIo.output("columns", meta.getColumns());
        assertEquals(table("auth", "users"), meta.getTable());
        assertEquals(List.of("id", "name"), meta.getColumns());
        assertEquals(List.of("id"), meta.getPrimaryKeyColumns());
        assertEquals(1, meta.getReferencedTables().size());
        assertTrue(meta.hasPrimaryKey());
    }

    @Test
    void shouldThrowWhenTableIsNull() {
        TestIo.input("table", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new TableMetadataDomainValueObj(null, List.of("id"), List.of(), List.of()));
    }

    @Test
    void shouldAcceptNullListsAsEmpty() {
        TableMetadataDomainValueObj meta = new TableMetadataDomainValueObj(table("auth", "users"), null, null, null);
        TestIo.input("columns", (Object) null);
        TestIo.output("columns", meta.getColumns());
        TestIo.output("hasPrimaryKey", meta.hasPrimaryKey());
        assertEquals(List.of(), meta.getColumns());
        assertEquals(List.of(), meta.getPrimaryKeyColumns());
        assertEquals(List.of(), meta.getReferencedTables());
        assertFalse(meta.hasPrimaryKey());
    }

    @Test
    void shouldReturnEmptyStatementsForNullOrRows() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        TestIo.input("rows", "null");
        TestIo.output("nullRows", meta.generateInserts(null).size());
        TestIo.output("emptyRows", meta.generateInserts(List.of()).size());
        assertTrue(meta.generateInserts(null).isEmpty());
        assertTrue(meta.generateInserts(List.of()).isEmpty());
    }

    @Test
    void shouldGenerateSingleStatementForSmallBatch() {
        TableMetadataDomainValueObj meta = metadata(List.of("id", "name"), List.of("id"), List.of());
        List<String> sqls = meta.generateInserts(List.<Object[]>of(new Object[] { "1", "Ann" }, new Object[] { "2", "Bo" }));
        TestIo.input("rows", 2);
        TestIo.output("statementCount", sqls.size());
        assertEquals(1, sqls.size());
        assertTrue(sqls.get(0).startsWith("INSERT INTO \"auth\".\"users\" (\"id\",\"name\") VALUES "));
        assertTrue(sqls.get(0).contains("('1','Ann'),('2','Bo')"));
    }

    @Test
    void shouldSplitStatementsByMaxRows() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i <= TableMetadataDomainValueObj.MAX_ROWS_PER_STATEMENT; i++) {
            rows.add(new Object[] { String.valueOf(i) });
        }
        List<String> sqls = meta.generateInserts(rows);
        TestIo.input("rows", rows.size());
        TestIo.output("statementCount", sqls.size());
        assertEquals(2, sqls.size());
    }

    @Test
    void shouldSplitStatementsByMaxBytes() {
        TableMetadataDomainValueObj meta = metadata(List.of("payload"), List.of(), List.of());
        String big = "x".repeat(TableMetadataDomainValueObj.MAX_BYTES_PER_STATEMENT);
        List<String> sqls = meta.generateInserts(List.<Object[]>of(new Object[] { big }, new Object[] { big }));
        TestIo.input("bigRowBytes", TableMetadataDomainValueObj.MAX_BYTES_PER_STATEMENT);
        TestIo.output("statementCount", sqls.size());
        assertEquals(2, sqls.size());
    }

    @Test
    void shouldThrowWhenGenerateInsertWithoutColumns() {
        TableMetadataDomainValueObj meta = new TableMetadataDomainValueObj(table("auth", "users"), List.of(), List.of(),
                List.of());
        TestIo.input("columns", List.of());
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> meta.generateInsert(List.<Object[]>of(new Object[] { "1" })));
    }

    @Test
    void shouldThrowWhenGenerateInsertBatchIsNullOrEmpty() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        TestIo.input("batch", "null");
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> meta.generateInsert(null));
        TestIo.output("exceptionEmpty", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> meta.generateInsert(List.of()));
    }

    @Test
    void shouldUseDoNothingConflictClauseWithoutPrimaryKey() {
        TableMetadataDomainValueObj meta = metadata(List.of("a", "b"), List.of(), List.of());
        String sql = meta.generateInsert(List.<Object[]>of(new Object[] { "1", "x" }));
        TestIo.input("primaryKeyColumns", List.of());
        TestIo.output("conflictClause", "ON CONFLICT DO NOTHING");
        assertTrue(sql.endsWith(" ON CONFLICT DO NOTHING;"));
        assertFalse(sql.contains("DO UPDATE"));
    }

    @Test
    void shouldUseDoUpdateConflictClauseWithPrimaryKey() {
        TableMetadataDomainValueObj meta = metadata(List.of("id", "name", "tag"), List.of("id"), List.of());
        String sql = meta.generateInsert(List.<Object[]>of(new Object[] { "1", "Ann", "t1" }));
        TestIo.input("primaryKeyColumns", List.of("id"));
        TestIo.output("conflictClause", "DO UPDATE SET");
        assertTrue(sql.endsWith(" ON CONFLICT (\"id\") DO UPDATE SET \"name\"=EXCLUDED.\"name\", \"tag\"=EXCLUDED.\"tag\";"));
    }

    @Test
    void shouldFallbackUpdateColumnWhenAllColumnsArePrimaryKey() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of("id"), List.of());
        String sql = meta.generateInsert(List.<Object[]>of(new Object[] { "1" }));
        TestIo.input("allColumnsArePk", true);
        TestIo.output("conflictClause", "DO UPDATE SET \"id\"");
        assertTrue(sql.endsWith(" ON CONFLICT (\"id\") DO UPDATE SET \"id\"=EXCLUDED.\"id\";"));
    }

    @Test
    void shouldThrowWhenRowLengthMismatch() {
        TableMetadataDomainValueObj meta = metadata(List.of("id", "name"), List.of(), List.of());
        TestIo.input("rowLength", 1);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> meta.generateInsert(List.<Object[]>of(new Object[] { "1" })));
    }

    @Test
    void shouldThrowWhenRowIsNull() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        List<Object[]> rows = new ArrayList<>();
        rows.add(null);
        TestIo.input("row", "null");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> meta.generateInsert(rows));
    }

    @Test
    void shouldQuoteAndEscapeIdentifier() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        TestIo.input("identifier", "a\"b");
        TestIo.output("quoted", meta.quoteIdentifier("a\"b"));
        assertEquals("\"a\"\"b\"", meta.quoteIdentifier("a\"b"));
        assertEquals("\"col\"", meta.quoteIdentifier("col"));
    }

    @Test
    void shouldThrowWhenQuoteIdentifierIsNullOrEmpty() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        TestIo.input("identifier", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> meta.quoteIdentifier(null));
        TestIo.output("exceptionEmpty", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> meta.quoteIdentifier(""));
    }

    @Test
    void shouldRenderNullLiteral() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        TestIo.input("value", (Object) null);
        TestIo.output("literal", meta.literal(null));
        assertEquals("NULL", meta.literal(null));
    }

    @Test
    void shouldRenderByteArrayLiteral() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        byte[] bytes = new byte[] { 0x01, (byte) 0xAB };
        TestIo.input("value", "byte[2]");
        TestIo.output("literal", meta.literal(bytes));
        assertEquals("'\\x01ab'", meta.literal(bytes));
    }

    @Test
    void shouldRenderStringLiteralsWithEscapes() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        TestIo.input("value", "O'Reilly");
        TestIo.output("quoted", meta.literal("O'Reilly"));
        assertEquals("'O''Reilly'", meta.literal("O'Reilly"));
        TestIo.input("value", "a\\b");
        TestIo.output("escaped", meta.literal("a\\b"));
        assertEquals("E'a\\\\b'", meta.literal("a\\b"));
        TestIo.input("value", "plain");
        TestIo.output("plain", meta.literal("plain"));
        assertEquals("'plain'", meta.literal("plain"));
    }

    @Test
    void shouldRenderCharNumberAndBooleanLiterals() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        TestIo.input("value", 'c');
        TestIo.output("char", meta.literal('c'));
        assertEquals("'c'", meta.literal('c'));
        TestIo.input("value", 42);
        TestIo.output("number", meta.literal(42));
        assertEquals("42", meta.literal(42));
        TestIo.input("value", true);
        TestIo.output("boolean", meta.literal(true));
        assertEquals("true", meta.literal(true));
    }

    @Test
    void shouldRenderTimeLiterals() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        TestIo.input("value", "2024-01-02 03:04:05");
        TestIo.output("timestamp", meta.literal(Timestamp.valueOf("2024-01-02 03:04:05")));
        assertEquals("'2024-01-02T03:04:05'", meta.literal(Timestamp.valueOf("2024-01-02 03:04:05")));
        TestIo.input("value", "2024-01-02");
        TestIo.output("date", meta.literal(Date.valueOf("2024-01-02")));
        assertEquals("'2024-01-02'", meta.literal(Date.valueOf("2024-01-02")));
        TestIo.input("value", "03:04:05");
        TestIo.output("time", meta.literal(Time.valueOf("03:04:05")));
        assertEquals("'03:04:05'", meta.literal(Time.valueOf("03:04:05")));
    }

    @Test
    void shouldRenderOtherObjectAsQuotedToString() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of(), List.of());
        Object other = new Object() {
            @Override
            public String toString() {
                return "custom";
            }
        };
        TestIo.input("value", "custom-object");
        TestIo.output("literal", meta.literal(other));
        assertEquals("'custom'", meta.literal(other));
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        TableMetadataDomainValueObj meta = metadata(List.of("id"), List.of("id"), List.of());
        TableMetadataDomainValueObj same = metadata(List.of("id"), List.of("id"), List.of());
        TableMetadataDomainValueObj diff = metadata(List.of("id"), List.of(), List.of());
        TestIo.input("left", meta.toString());
        TestIo.output("equalsSame", meta.equals(same));
        assertEquals(meta, same);
        assertEquals(meta.hashCode(), same.hashCode());
        assertNotEquals(meta, diff);
        assertTrue(meta.equals(meta));
        assertFalse(meta.equals(null));
        assertFalse(meta.equals("other"));
        assertNotNull(meta.toString());
        assertTrue(meta.toString().contains("users"));
    }

}
