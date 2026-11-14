package com.drizzlepal.domains.auth.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.BackupExportFailedAppException;
import com.drizzlepal.domains.auth.application.model.BackupManifestAppModel;
import com.drizzlepal.domains.auth.application.model.BackupObjectFileAppModel;
import com.drizzlepal.domains.auth.application.model.ObjectEntryAppModel;
import com.drizzlepal.domains.auth.application.model.TableEntryAppModel;
import com.drizzlepal.domains.auth.application.model.TableSqlFileAppModel;

/**
 * {@link BackupArchiveWriterImplInfraPort} 单元测试：zip 备份包写出（manifest/sql/objects、条目名校验、sanitize）。
 */
class BackupArchiveWriterImplInfraPortTest {

    private static final BackupManifestAppModel MANIFEST = new BackupManifestAppModel(
            2, "2026-08-12T10:00:00",
            List.of(new TableEntryAppModel("public", "users", 5L)),
            1, 5L,
            List.of(new ObjectEntryAppModel("b1", "obj1", "text/plain", 5L)),
            1, 5L);

    private static final List<TableSqlFileAppModel> FILES = List.of(
            new TableSqlFileAppModel("public", "users", 5L,
                    "CREATE TABLE users (id serial primary key);\nINSERT INTO users VALUES (1, 'alice');\n"));

    @Test
    void write_nullManifest_shouldThrow() {
        TestIo.input("manifest", "null");

        assertThrows(IllegalArgumentException.class,
                () -> new BackupArchiveWriterImplInfraPort().write(null, FILES, List.of()));

        TestIo.output("thrown", true);
    }

    @Test
    void write_nullFiles_shouldThrow() {
        TestIo.input("files", "null");

        assertThrows(IllegalArgumentException.class,
                () -> new BackupArchiveWriterImplInfraPort().write(MANIFEST, null, List.of()));

        TestIo.output("thrown", true);
    }

    @Test
    void write_normal_shouldProduceZip() throws Exception {
        TestIo.input("fileCount", FILES.size());

        byte[] zip = new BackupArchiveWriterImplInfraPort()
                .write(MANIFEST, FILES, List.of(new BackupObjectFileAppModel("b1", "obj1", "text/plain", "hi".getBytes())));

        TestIo.output("zipSize", zip.length);
        assertNotNull(zip);
        assertTrue(zip.length > 0);

        // 校验 zip 内容可解析
        try (ZipInputStream zis = new ZipInputStream(
                new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            boolean hasManifest = false;
            boolean hasSql = false;
            boolean hasObject = false;
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.getName().equals("manifest.json")) {
                    hasManifest = true;
                } else if (entry.getName().startsWith("sql/") && entry.getName().endsWith(".sql")) {
                    hasSql = true;
                } else if (entry.getName().startsWith("objects/")) {
                    hasObject = true;
                }
            }
            assertTrue(hasManifest);
            assertTrue(hasSql);
            assertTrue(hasObject);
        }
    }

    @Test
    void write_noObjects_shouldStillProduceZip() throws Exception {
        byte[] zip = new BackupArchiveWriterImplInfraPort().write(MANIFEST, FILES, List.of());

        TestIo.output("zipSize", zip.length);
        assertNotNull(zip);
        assertTrue(zip.length > 0);
    }

    @Test
    void objectEntryName_normal() {
        TestIo.input("objectKey", "obj1");
        String result = BackupArchiveWriterImplInfraPort.objectEntryName(
                new BackupObjectFileAppModel("b1", "obj1", "text/plain", new byte[0]));
        TestIo.output("entryName", result);
        assertEquals("b1/obj1", result);
    }

    @Test
    void objectEntryName_keyStartsWithSlash_shouldThrow() {
        TestIo.input("objectKey", "/obj1");
        assertThrows(BackupExportFailedAppException.class,
                () -> BackupArchiveWriterImplInfraPort.objectEntryName(
                        new BackupObjectFileAppModel("b1", "/obj1", "text/plain", new byte[0])));
        TestIo.output("thrown", true);
    }

    @Test
    void objectEntryName_keyContainsBackslash_shouldThrow() {
        TestIo.input("objectKey", "a\\b");
        assertThrows(BackupExportFailedAppException.class,
                () -> BackupArchiveWriterImplInfraPort.objectEntryName(
                        new BackupObjectFileAppModel("b1", "a\\b", "text/plain", new byte[0])));
        TestIo.output("thrown", true);
    }

    @Test
    void objectEntryName_keyEmptySegment_shouldThrow() {
        TestIo.input("objectKey", "a//b");
        assertThrows(BackupExportFailedAppException.class,
                () -> BackupArchiveWriterImplInfraPort.objectEntryName(
                        new BackupObjectFileAppModel("b1", "a//b", "text/plain", new byte[0])));
        TestIo.output("thrown", true);
    }

    @Test
    void objectEntryName_keyDotSegment_shouldThrow() {
        TestIo.input("objectKey", "a/./b");
        assertThrows(BackupExportFailedAppException.class,
                () -> BackupArchiveWriterImplInfraPort.objectEntryName(
                        new BackupObjectFileAppModel("b1", "a/./b", "text/plain", new byte[0])));
        TestIo.output("thrown", true);
    }

    @Test
    void objectEntryName_keyDotDotSegment_shouldThrow() {
        TestIo.input("objectKey", "a/../b");
        assertThrows(BackupExportFailedAppException.class,
                () -> BackupArchiveWriterImplInfraPort.objectEntryName(
                        new BackupObjectFileAppModel("b1", "a/../b", "text/plain", new byte[0])));
        TestIo.output("thrown", true);
    }

    @Test
    void write_specialSchemaTable_sanitized() throws Exception {
        BackupManifestAppModel manifest = new BackupManifestAppModel(
                2, "t", List.of(), 0, 0L, List.of(), 0, 0L);
        List<TableSqlFileAppModel> files = List.of(
                new TableSqlFileAppModel("my.schema", "my-table", 1L, "select 1;"));
        TestIo.input("schema", "my.schema");

        byte[] zip = new BackupArchiveWriterImplInfraPort().write(manifest, files, List.of());

        TestIo.output("zipSize", zip.length);
        assertNotNull(zip);
        assertTrue(zip.length > 0);
    }
}
