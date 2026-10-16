package com.drizzlepal.domains.auth.domain.service;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link SqlStatementSplitter} 单元测试：引号、注释感知的分号切割。
 */
class SqlStatementSplitterTest {

    @Test
    void shouldSplitBySemicolonAndStripTrailingSemicolon() {
        TestIo.input("script", "INSERT INTO t VALUES (1);INSERT INTO t VALUES (2);");
        List<String> statements = SqlStatementSplitter.split("INSERT INTO t VALUES (1);INSERT INTO t VALUES (2);");
        TestIo.output("statements", statements);
        assertEquals(List.of("INSERT INTO t VALUES (1)", "INSERT INTO t VALUES (2)"), statements);
    }

    @Test
    void shouldNotSplitInsideSingleQuotedString() {
        String script = "INSERT INTO t VALUES ('a;b');INSERT INTO t VALUES ('c');";
        TestIo.input("script", script);
        List<String> statements = SqlStatementSplitter.split(script);
        TestIo.output("statements", statements);
        assertEquals(2, statements.size());
        assertEquals("INSERT INTO t VALUES ('a;b')", statements.get(0));
    }

    @Test
    void shouldNotSplitInsideEscapedStringWithBackslash() {
        String script = "INSERT INTO t VALUES (E'a\\';b');INSERT INTO t VALUES ('c');";
        TestIo.input("script", script);
        List<String> statements = SqlStatementSplitter.split(script);
        TestIo.output("statements", statements);
        assertEquals(2, statements.size());
        assertEquals("INSERT INTO t VALUES (E'a\\';b')", statements.get(0));
    }

    @Test
    void shouldNotSplitInsideDoubledQuoteEscape() {
        String script = "INSERT INTO t VALUES ('it''s;a');INSERT INTO t VALUES ('c');";
        TestIo.input("script", script);
        List<String> statements = SqlStatementSplitter.split(script);
        TestIo.output("statements", statements);
        assertEquals(2, statements.size());
        assertEquals("INSERT INTO t VALUES ('it''s;a')", statements.get(0));
    }

    @Test
    void shouldNotSplitInsideQuotedIdentifier() {
        String script = "INSERT INTO \"we;ird\" VALUES (1);INSERT INTO t VALUES (2);";
        TestIo.input("script", script);
        List<String> statements = SqlStatementSplitter.split(script);
        TestIo.output("statements", statements);
        assertEquals(2, statements.size());
        assertEquals("INSERT INTO \"we;ird\" VALUES (1)", statements.get(0));
    }

    @Test
    void shouldNotTreatSemicolonInLineCommentAsSeparator() {
        String script = "-- a; comment\nINSERT INTO t VALUES (1);";
        TestIo.input("script", script);
        List<String> statements = SqlStatementSplitter.split(script);
        TestIo.output("statements", statements);
        assertEquals(1, statements.size());
        assertEquals("-- a; comment\nINSERT INTO t VALUES (1)", statements.get(0));
    }

    @Test
    void shouldNotTreatSemicolonInBlockCommentAsSeparator() {
        String script = "/* a;b */ INSERT INTO t VALUES (1);";
        TestIo.input("script", script);
        List<String> statements = SqlStatementSplitter.split(script);
        TestIo.output("statements", statements);
        assertEquals(1, statements.size());
        assertEquals("/* a;b */ INSERT INTO t VALUES (1)", statements.get(0));
    }

    @Test
    void shouldSkipCommentOnlySegments() {
        String script = "-- only a comment;\nINSERT INTO t VALUES (1);";
        TestIo.input("script", script);
        List<String> statements = SqlStatementSplitter.split(script);
        TestIo.output("statements", statements);
        assertEquals(1, statements.size());
        assertTrue(statements.get(0).endsWith("INSERT INTO t VALUES (1)"), statements.get(0));
    }

    @Test
    void shouldKeepLastStatementWithoutTrailingSemicolon() {
        TestIo.input("script", "SELECT 1;SELECT 2");
        List<String> statements = SqlStatementSplitter.split("SELECT 1;SELECT 2");
        TestIo.output("statements", statements);
        assertEquals(List.of("SELECT 1", "SELECT 2"), statements);
    }

    @Test
    void shouldReturnEmptyListWhenScriptIsEmpty() {
        TestIo.input("script", "");
        List<String> statements = SqlStatementSplitter.split("");
        TestIo.output("statements", statements);
        assertTrue(statements.isEmpty());
    }

    @Test
    void shouldReturnEmptyListWhenScriptIsNull() {
        TestIo.input("script", (Object) null);
        List<String> statements = SqlStatementSplitter.split(null);
        TestIo.output("statements", statements);
        assertTrue(statements.isEmpty());
    }

}
