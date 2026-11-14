package com.drizzlepal.domains.auth.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidAppException;
import com.drizzlepal.domains.auth.application.model.BackupArchiveAppModel;
import com.drizzlepal.domains.auth.application.model.BackupManifestAppModel;
import com.drizzlepal.domains.auth.application.model.BackupObjectFileAppModel;
import com.drizzlepal.domains.auth.application.model.ObjectEntryAppModel;
import com.drizzlepal.domains.auth.application.model.TableEntryAppModel;
import com.drizzlepal.domains.auth.domain.model.valueobject.ScriptFileDomainValueObj;

/**
 * {@link BackupArchiveReaderImplInfraPort} 单元测试：zip 备份包解析（manifest/sql/objects、ZipSlip、清单一致性）。
 */
class BackupArchiveReaderImplInfraPortTest {

    private static final String MANIFEST_JSON = """
            {"version":2,"createdAt":"2026-08-12T10:00:00","tables":\
            [{"schema":"public","table":"users","rows":5}],"totalTables":1,"totalRows":5,\
            "objects":[{"bucket":"b1","objectKey":"obj1","contentType":"text/plain","size":5}],\
            "totalObjects":1,"objectBytes":5}
            """;

    private static byte[] zip(Map<String, byte[]> entries) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(bos, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                zos.putNextEntry(new ZipEntry(e.getKey()));
                zos.write(e.getValue());
                zos.closeEntry();
            }
        }
        return bos.toByteArray();
    }

    @Test
    void read_nullZipBytes_shouldThrow() {
        BackupArchiveReaderImplInfraPort reader = new BackupArchiveReaderImplInfraPort();

        TestIo.input("zipBytes", "null");

        assertThrows(BackupArchiveInvalidAppException.class, () -> reader.read(null));

        TestIo.output("thrown", true);
    }

    @Test
    void read_emptyZipBytes_shouldThrow() {
        BackupArchiveReaderImplInfraPort reader = new BackupArchiveReaderImplInfraPort();

        TestIo.input("zipBytes", "[]");

        assertThrows(BackupArchiveInvalidAppException.class, () -> reader.read(new byte[0]));

        TestIo.output("thrown", true);
    }

    @Test
    void read_normalZip_shouldParseManifestScriptsAndObjects() throws Exception {
        byte[] sql = ("CREATE TABLE users (id serial primary key);\n" + "INSERT INTO users VALUES (1, 'alice');\n")
                .getBytes(StandardCharsets.UTF_8);
        byte[] object = "hello".getBytes(StandardCharsets.UTF_8);
        byte[] zip = zip(Map.of(
                "manifest.json", MANIFEST_JSON.getBytes(StandardCharsets.UTF_8),
                "sql/public/users.sql", sql,
                "objects/b1/obj1", object));

        TestIo.input("zipSize", zip.length);

        BackupArchiveReaderImplInfraPort reader = new BackupArchiveReaderImplInfraPort();
        BackupArchiveAppModel model = reader.read(zip);

        TestIo.output("scriptCount", model.getScripts().size());
        TestIo.output("objectCount", model.getObjects().size());
        assertNotNull(model.getManifest());
        assertTrue(model.getScripts().size() >= 1);
        assertEquals(1, model.getObjects().size());
        assertEquals("sql/public/users.sql", model.getScripts().get(0).getName());
        assertEquals("obj1", model.getObjects().get(0).getObjectKey());
        assertEquals("hello",
                new String(model.getObjects().get(0).getContent(), StandardCharsets.UTF_8));
    }

    @Test
    void read_missingManifest_shouldThrow() throws Exception {
        byte[] zip = zip(Map.of("sql/public/users.sql",
                "select 1;".getBytes(StandardCharsets.UTF_8)));

        TestIo.input("zipSize", zip.length);

        BackupArchiveReaderImplInfraPort reader = new BackupArchiveReaderImplInfraPort();
        assertThrows(BackupArchiveInvalidAppException.class, () -> reader.read(zip));

        TestIo.output("thrown", true);
    }

    @Test
    void read_zipSlipEntry_shouldThrow() throws Exception {
        byte[] zip = zip(Map.of(
                "manifest.json", MANIFEST_JSON.getBytes(StandardCharsets.UTF_8),
                "../etc/passwd", "x".getBytes(StandardCharsets.UTF_8)));

        TestIo.input("zipSize", zip.length);

        BackupArchiveReaderImplInfraPort reader = new BackupArchiveReaderImplInfraPort();
        assertThrows(BackupArchiveInvalidAppException.class, () -> reader.read(zip));

        TestIo.output("thrown", true);
    }

    @Test
    void read_legacyVersionWithObject_shouldThrow() throws Exception {
        String legacyManifest = """
                {"version":1,"createdAt":"2026-08-12T10:00:00","tables":[],\
                "totalTables":0,"totalRows":0,"objects":[{"bucket":"b","objectKey":"o","contentType":"t","size":1}],\
                "totalObjects":1,"objectBytes":1}
                """;
        byte[] zip = zip(Map.of(
                "manifest.json", legacyManifest.getBytes(StandardCharsets.UTF_8),
                "objects/b/o", "x".getBytes(StandardCharsets.UTF_8)));

        TestIo.input("zipSize", zip.length);

        BackupArchiveReaderImplInfraPort reader = new BackupArchiveReaderImplInfraPort();
        assertThrows(BackupArchiveInvalidAppException.class, () -> reader.read(zip));

        TestIo.output("thrown", true);
    }

    @Test
    void read_objectCountMismatch_shouldThrow() throws Exception {
        String mismatchManifest = """
                {"version":2,"createdAt":"2026-08-12T10:00:00","tables":[],\
                "totalTables":0,"totalRows":0,"objects":[{"bucket":"b","objectKey":"o1","contentType":"t","size":1},\
                {"bucket":"b","objectKey":"o2","contentType":"t","size":1}],\
                "totalObjects":2,"objectBytes":2}
                """;
        byte[] zip = zip(Map.of(
                "manifest.json", mismatchManifest.getBytes(StandardCharsets.UTF_8),
                "objects/b/o1", "x".getBytes(StandardCharsets.UTF_8)));

        TestIo.input("zipSize", zip.length);

        BackupArchiveReaderImplInfraPort reader = new BackupArchiveReaderImplInfraPort();
        assertThrows(BackupArchiveInvalidAppException.class, () -> reader.read(zip));

        TestIo.output("thrown", true);
    }

    @Test
    void read_objectSizeMismatch_shouldThrow() throws Exception {
        String sizeManifest = """
                {"version":2,"createdAt":"2026-08-12T10:00:00","tables":[],\
                "totalTables":0,"totalRows":0,"objects":[{"bucket":"b","objectKey":"o1","contentType":"t","size":100}],\
                "totalObjects":1,"objectBytes":100}
                """;
        byte[] zip = zip(Map.of(
                "manifest.json", sizeManifest.getBytes(StandardCharsets.UTF_8),
                "objects/b/o1", "x".getBytes(StandardCharsets.UTF_8)));

        TestIo.input("zipSize", zip.length);

        BackupArchiveReaderImplInfraPort reader = new BackupArchiveReaderImplInfraPort();
        assertThrows(BackupArchiveInvalidAppException.class, () -> reader.read(zip));

        TestIo.output("thrown", true);
    }

    @Test
    void read_sqlEntryWithoutDotSql_shouldNotCreateScript() throws Exception {
        byte[] zip = zip(Map.of(
                "manifest.json", """
                        {"version":2,"createdAt":"t","tables":[],"totalTables":0,"totalRows":0,\
                        "objects":[],"totalObjects":0,"objectBytes":0}
                        """.getBytes(StandardCharsets.UTF_8),
                "sql/public/users.txt", "select 1;".getBytes(StandardCharsets.UTF_8)));

        TestIo.input("zipSize", zip.length);

        BackupArchiveReaderImplInfraPort reader = new BackupArchiveReaderImplInfraPort();
        BackupArchiveAppModel model = reader.read(zip);

        TestIo.output("scriptCount", model.getScripts().size());
        assertTrue(model.getScripts().isEmpty());
    }

    // ---------------------------------------------------------------
    // split(String) 静态方法：SQL 语句拆分各分支
    // ---------------------------------------------------------------

    @Test
    void split_null_shouldReturnEmpty() {
        TestIo.input("script", "null");
        List<String> result = BackupArchiveReaderImplInfraPort.split(null);
        TestIo.output("size", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void split_empty_shouldReturnEmpty() {
        TestIo.input("script", "");
        List<String> result = BackupArchiveReaderImplInfraPort.split("");
        TestIo.output("size", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void split_singleStatement() {
        TestIo.input("script", "select 1;");
        List<String> result = BackupArchiveReaderImplInfraPort.split("select 1;");
        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        assertEquals("select 1", result.get(0));
    }

    @Test
    void split_multipleStatements() {
        TestIo.input("script", "create table t (id int); insert into t values (1);");
        List<String> result = BackupArchiveReaderImplInfraPort
                .split("create table t (id int); insert into t values (1);");
        TestIo.output("size", result.size());
        assertEquals(2, result.size());
    }

    @Test
    void split_lineComment() {
        List<String> result = BackupArchiveReaderImplInfraPort.split("-- comment\nselect 1;");
        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void split_blockComment() {
        List<String> result = BackupArchiveReaderImplInfraPort.split("/* block */ select 1;");
        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void split_stringWithSemicolon() {
        List<String> result = BackupArchiveReaderImplInfraPort.split("insert into t values ('a;b');");
        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        assertEquals("insert into t values ('a;b')", result.get(0));
    }

    @Test
    void split_quotedIdentifier() {
        List<String> result = BackupArchiveReaderImplInfraPort.split("select \"a;b\" from t;");
        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void split_blankOnly() {
        List<String> result = BackupArchiveReaderImplInfraPort.split("   \n  \t  ");
        TestIo.output("size", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void split_trailingContentNoSemicolon() {
        List<String> result = BackupArchiveReaderImplInfraPort.split("select 1");
        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        assertEquals("select 1", result.get(0));
    }

    @Test
    void split_scriptFileRoundTrip() {
        List<String> statements = List.of("create table t (id int);", "insert into t values (1);");
        ScriptFileDomainValueObj script = new ScriptFileDomainValueObj("sql/public/t.sql", statements);
        TestIo.input("scriptName", script.getName());
        assertEquals("sql/public/t.sql", script.getName());
        assertEquals(2, script.getStatements().size());
        TestIo.output("statementCount", script.getStatements().size());
    }
}
