package com.drizzlepal.domains.auth.infrastructure.port;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidAppException;
import com.drizzlepal.domains.auth.application.model.BackupArchiveAppModel;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link BackupArchiveReaderImplInfraPort} 单元测试：ZipSlip 路径校验、SQL 拆分注释/字符串、对象条目配对校验。 */
class BackupArchiveReaderImplInfraPortTest {

    private static final String MANIFEST_JSON = """
            {"version":2,"createdAt":"2026-08-12T10:00:00","tables":[],"totalTables":0,"totalRows":0,
            "objects":[{"bucket":"b1","objectKey":"obj1","contentType":"image/png","size":3}],"totalObjects":1,"objectBytes":3}
            """;

    private static final String MANIFEST_NO_OBJECTS = """
            {"version":2,"createdAt":"2026-08-12T10:00:00","tables":[],"totalTables":0,"totalRows":0,
            "objects":[],"totalObjects":0,"objectBytes":0}
            """;

    private static final String LEGACY_MANIFEST = """
            {"version":1,"createdAt":"2026-08-12T10:00:00","tables":[],"totalTables":0,"totalRows":0,
            "objects":[],"totalObjects":0,"objectBytes":0}
            """;

    private byte[] zip(List<ZipEntryContent> entries) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (ZipEntryContent e : entries) {
                ZipEntry entry = new ZipEntry(e.name);
                zos.putNextEntry(entry);
                zos.write(e.content);
                zos.closeEntry();
            }
        }
        return baos.toByteArray();
    }

    private record ZipEntryContent(String name, byte[] content) {}

    @Test
    void read_shouldParseManifestSqlAndObjects() throws Exception {
        String sql = "CREATE TABLE t (id int);INSERT INTO t VALUES (1);";
        byte[] zipBytes = zip(List.of(
                new ZipEntryContent("manifest.json", MANIFEST_JSON.getBytes(StandardCharsets.UTF_8)),
                new ZipEntryContent("sql/001_init.sql", sql.getBytes(StandardCharsets.UTF_8)),
                new ZipEntryContent("objects/obj1", new byte[] {1, 2, 3})));

        TestIo.input("zipSize", zipBytes.length);
        BackupArchiveAppModel model = new BackupArchiveReaderImplInfraPort().read(zipBytes);
        TestIo.output("scriptsSize", model.getScripts().size());
        TestIo.output("objectsSize", model.getObjects().size());

        assertNotNull(model.getManifest());
        assertEquals(1, model.getScripts().size());
        assertEquals(2, model.getScripts().get(0).getStatements().size());
        assertEquals("CREATE TABLE t (id int)", model.getScripts().get(0).getStatements().get(0));
        assertEquals("INSERT INTO t VALUES (1)", model.getScripts().get(0).getStatements().get(1));
        assertEquals(1, model.getObjects().size());
        assertEquals("obj1", model.getObjects().get(0).getObjectKey());
        assertArrayEquals(new byte[] {1, 2, 3}, model.getObjects().get(0).getContent());
    }

    @Test
    void read_shouldRejectNullOrEmptyZip() {
        TestIo.input("zipBytes", "null");
        assertThrows(BackupArchiveInvalidAppException.class, () -> new BackupArchiveReaderImplInfraPort().read(null));
        TestIo.input("zipBytes", "empty");
        assertThrows(BackupArchiveInvalidAppException.class,
                () -> new BackupArchiveReaderImplInfraPort().read(new byte[0]));
        TestIo.output("rejected", true);
    }

    @Test
    void read_shouldRejectMissingManifest() throws Exception {
        byte[] zipBytes = zip(List.of(
                new ZipEntryContent("sql/001_init.sql", "SELECT 1;".getBytes(StandardCharsets.UTF_8))));
        TestIo.input("hasManifest", false);
        assertThrows(BackupArchiveInvalidAppException.class, () -> new BackupArchiveReaderImplInfraPort().read(zipBytes));
        TestIo.output("rejected", true);
    }

    @Test
    void read_shouldRejectZipSlipPathWithDotDot() throws Exception {
        byte[] zipBytes = zip(List.of(
                new ZipEntryContent("manifest.json", MANIFEST_JSON.getBytes(StandardCharsets.UTF_8)),
                new ZipEntryContent("../../etc/passwd", new byte[0])));
        TestIo.input("entryName", "../../etc/passwd");
        assertThrows(BackupArchiveInvalidAppException.class, () -> new BackupArchiveReaderImplInfraPort().read(zipBytes));
        TestIo.output("rejected", true);
    }

    @Test
    void read_shouldSkipDirectoryEntries() throws Exception {
        String sql = "SELECT 1;";
        byte[] zipBytes = zip(List.of(
                new ZipEntryContent("manifest.json", MANIFEST_NO_OBJECTS.getBytes(StandardCharsets.UTF_8)),
                new ZipEntryContent("sql/", new byte[0]),
                new ZipEntryContent("sql/001_init.sql", sql.getBytes(StandardCharsets.UTF_8))));
        TestIo.input("hasDirEntry", true);
        BackupArchiveAppModel model = new BackupArchiveReaderImplInfraPort().read(zipBytes);
        TestIo.output("scriptsSize", model.getScripts().size());
        assertEquals(1, model.getScripts().size());
    }

    @Test
    void split_shouldReturnEmptyForNullOrEmpty() {
        TestIo.input("script", "null");
        assertTrue(new BackupArchiveReaderImplInfraPort().split(null).isEmpty());
        TestIo.input("script", "empty");
        assertTrue(new BackupArchiveReaderImplInfraPort().split("").isEmpty());
        TestIo.output("empty", true);
    }

    @Test
    void split_shouldSplitBySemicolon() {
        TestIo.input("script", "A;B;");
        List<String> result = new BackupArchiveReaderImplInfraPort().split("A;B;");
        TestIo.output("count", result.size());
        assertEquals(List.of("A", "B"), result);
    }

    @Test
    void split_shouldSplitTwoStatementsNoNewline() {
        TestIo.input("script", "CREATE TABLE t (id int);INSERT INTO t VALUES (1);");
        List<String> result = new BackupArchiveReaderImplInfraPort().split("CREATE TABLE t (id int);INSERT INTO t VALUES (1);");
        TestIo.output("count", result.size());
        assertEquals(List.of("CREATE TABLE t (id int)", "INSERT INTO t VALUES (1)"), result);
    }

    @Test
    void split_shouldPreserveLineCommentContent() {
        TestIo.input("script", "-- comment\nSELECT 1;");
        List<String> result = new BackupArchiveReaderImplInfraPort().split("-- comment\nSELECT 1;");
        TestIo.output("count", result.size());
        assertEquals(1, result.size());
        assertTrue(result.get(0).contains("-- comment"));
    }

    @Test
    void split_shouldPreserveBlockCommentContent() {
        TestIo.input("script", "/* block */SELECT 1;");
        List<String> result = new BackupArchiveReaderImplInfraPort().split("/* block */SELECT 1;");
        TestIo.output("count", result.size());
        assertEquals(1, result.size());
        assertTrue(result.get(0).contains("/* block */"));
    }

    @Test
    void split_shouldHandleSingleQuoteString() {
        TestIo.input("script", "SELECT 'a;b';");
        List<String> result = new BackupArchiveReaderImplInfraPort().split("SELECT 'a;b';");
        TestIo.output("count", result.size());
        assertEquals(List.of("SELECT 'a;b'"), result);
    }

    @Test
    void split_shouldHandleQuotedIdentifier() {
        TestIo.input("script", "SELECT \"a;b\";");
        List<String> result = new BackupArchiveReaderImplInfraPort().split("SELECT \"a;b\";");
        TestIo.output("count", result.size());
        assertEquals(List.of("SELECT \"a;b\""), result);
    }

    @Test
    void validateEntryName_shouldRejectNullOrBlank() {
        TestIo.input("name", "null");
        assertThrows(BackupArchiveInvalidAppException.class,
                () -> BackupArchiveReaderImplInfraPort.validateEntryName(null));
        TestIo.input("name", "blank");
        assertThrows(BackupArchiveInvalidAppException.class,
                () -> BackupArchiveReaderImplInfraPort.validateEntryName("   "));
        TestIo.output("rejected", true);
    }

    @Test
    void validateEntryName_shouldRejectDotDotSegment() {
        TestIo.input("name", "a/../b");
        assertThrows(BackupArchiveInvalidAppException.class,
                () -> BackupArchiveReaderImplInfraPort.validateEntryName("a/../b"));
        TestIo.output("rejected", true);
    }

    @Test
    void validateEntryName_shouldAcceptValidRelativePath() {
        TestIo.input("name", "sql/001_init.sql");
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> BackupArchiveReaderImplInfraPort.validateEntryName("sql/001_init.sql"));
        TestIo.output("accepted", true);
    }

    @Test
    void read_shouldRejectLegacyManifestWithObjects() throws Exception {
        String legacyWithObjects = """
                {"version":1,"createdAt":"2026-08-12T10:00:00","tables":[],"totalTables":0,"totalRows":0,
                "objects":[{"bucket":"b1","objectKey":"obj1","contentType":"image/png","size":3}],"totalObjects":1,"objectBytes":3}
                """;
        byte[] zipBytes = zip(List.of(
                new ZipEntryContent("manifest.json", legacyWithObjects.getBytes(StandardCharsets.UTF_8)),
                new ZipEntryContent("objects/obj1", new byte[] {1, 2, 3})));
        TestIo.input("manifestVersion", 1);
        assertThrows(BackupArchiveInvalidAppException.class, () -> new BackupArchiveReaderImplInfraPort().read(zipBytes));
        TestIo.output("rejected", true);
    }

    @Test
    void read_shouldRejectObjectSizeMismatch() throws Exception {
        String manifestWithWrongSize = """
                {"version":2,"createdAt":"2026-08-12T10:00:00","tables":[],"totalTables":0,"totalRows":0,
                "objects":[{"bucket":"b1","objectKey":"obj1","contentType":"image/png","size":999}],"totalObjects":1,"objectBytes":999}
                """;
        byte[] zipBytes = zip(List.of(
                new ZipEntryContent("manifest.json", manifestWithWrongSize.getBytes(StandardCharsets.UTF_8)),
                new ZipEntryContent("objects/obj1", new byte[] {1, 2, 3})));
        TestIo.input("manifestSize", 999);
        assertThrows(BackupArchiveInvalidAppException.class, () -> new BackupArchiveReaderImplInfraPort().read(zipBytes));
        TestIo.output("rejected", true);
    }

    @Test
    void read_shouldRejectObjectCountMismatch() throws Exception {
        byte[] zipBytes = zip(List.of(
                new ZipEntryContent("manifest.json", MANIFEST_JSON.getBytes(StandardCharsets.UTF_8)),
                new ZipEntryContent("objects/obj1", new byte[] {1, 2, 3}),
                new ZipEntryContent("objects/obj2", new byte[] {4, 5})));
        TestIo.input("manifestObjects", 1);
        assertThrows(BackupArchiveInvalidAppException.class, () -> new BackupArchiveReaderImplInfraPort().read(zipBytes));
        TestIo.output("rejected", true);
    }

    @Test
    void read_shouldAcceptLegacyManifestWithoutObjects() throws Exception {
        byte[] zipBytes = zip(List.of(
                new ZipEntryContent("manifest.json", LEGACY_MANIFEST.getBytes(StandardCharsets.UTF_8))));
        TestIo.input("manifestVersion", 1);
        BackupArchiveAppModel model = new BackupArchiveReaderImplInfraPort().read(zipBytes);
        TestIo.output("scriptsSize", model.getScripts().size());
        assertNotNull(model.getManifest());
        assertEquals(0, model.getScripts().size());
        assertTrue(model.getObjects().isEmpty());
    }

}
