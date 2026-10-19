package com.drizzlepal.domains.auth.application.backup;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidException;
import com.drizzlepal.domains.auth.domain.port.ScriptFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link BackupArchiveReader} 单元测试：正常解析与 Zip Slip 拒绝。
 */
class BackupArchiveReaderTest {

    private static final String MANIFEST_JSON = "{\"version\":1,\"createdAt\":\"2026-01-02T03:04:05\","
        + "\"tables\":[{\"schema\":\"auth\",\"table\":\"users\",\"rows\":1}],\"totalTables\":1,\"totalRows\":1}";

    private static byte[] zip(String entryName, byte[] content) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            zip.putNextEntry(new ZipEntry("manifest.json"));
            zip.write(MANIFEST_JSON.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry(entryName));
            zip.write(content);
            zip.closeEntry();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return out.toByteArray();
    }

    @Test
    void shouldReadManifestAndScripts() {
        byte[] zipBytes = zip("sql/auth/users.sql",
            "INSERT INTO \"auth\".\"users\" VALUES ('u1') ON CONFLICT DO NOTHING;".getBytes(StandardCharsets.UTF_8));
        BackupArchive archive = BackupArchiveReader.read(zipBytes);
        TestIo.input("entries", "manifest.json,sql/auth/users.sql");
        TestIo.output("totalTables", archive.manifest().totalTables());
        TestIo.output("scriptNames", archive.scripts().stream().map(ScriptFile::name).toList());
        assertEquals(1, archive.manifest().totalTables());
        assertEquals(1, archive.scripts().size());
        assertEquals("sql/auth/users.sql", archive.scripts().get(0).name());
        assertEquals(1, archive.scripts().get(0).statements().size());
    }

    @Test
    void shouldRejectZipSlipEntryName() {
        byte[] zipBytes = zip("../../etc/evil.sql", "SELECT 1;".getBytes(StandardCharsets.UTF_8));
        TestIo.input("entryName", "../../etc/evil.sql");
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> BackupArchiveReader.read(zipBytes));
    }

    @Test
    void shouldRejectAbsoluteEntryName() {
        byte[] zipBytes = zip("/etc/evil.sql", "SELECT 1;".getBytes(StandardCharsets.UTF_8));
        TestIo.input("entryName", "/etc/evil.sql");
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> BackupArchiveReader.read(zipBytes));
    }

    @Test
    void shouldRejectWhenManifestMissing() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            zip.putNextEntry(new ZipEntry("sql/auth/users.sql"));
            zip.write("SELECT 1;".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        TestIo.input("entries", "sql/auth/users.sql");
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> BackupArchiveReader.read(out.toByteArray()));
    }

    @Test
    void shouldRejectWhenZipIsEmpty() {
        TestIo.input("zipBytes", 0);
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> BackupArchiveReader.read(new byte[0]));
    }

    @Test
    void shouldValidateEntryNameDirectly() {
        TestIo.input("entryName", "sql/auth/users.sql");
        BackupArchiveReader.validateEntryName("sql/auth/users.sql");
        TestIo.output("valid", true);
        assertTrue(true);
    }

    @Test
    void shouldRejectBlankEntryName() {
        TestIo.input("entryName", " ");
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> BackupArchiveReader.validateEntryName(" "));
    }

}
