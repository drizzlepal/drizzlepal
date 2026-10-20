package com.drizzlepal.domains.auth.application.backup;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidException;
import com.drizzlepal.domains.auth.application.exception.BackupExportFailedException;
import com.drizzlepal.domains.auth.domain.port.ScriptFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link BackupArchiveWriter} + {@link BackupArchiveReader} 往返测试：数据库脚本与对象存储文件
 * 一并写入 zip（版本 2 清单），解析回读一致。
 */
class BackupArchiveWriterTest {

    @Test
    void shouldWriteAndReadArchiveWithObjects() {
        BackupManifest manifest = new BackupManifest(BackupManifest.CURRENT_VERSION, "2026-01-02T03:04:05",
            List.of(new BackupManifest.TableEntry("auth", "users", 1L)), 1, 1L,
            List.of(new BackupManifest.ObjectEntry("drizzlepal-content", "content/c1/a.png", "image/png", 4L),
                new BackupManifest.ObjectEntry("drizzlepal-content", "content/c2/b.svg", "image/svg+xml", 3L)),
            2, 7L);
        List<TableSqlFile> sqlFiles = List
            .of(new TableSqlFile("auth", "users", 1L, "INSERT INTO \"auth\".\"users\" VALUES ('u1');"));
        List<BackupObjectFile> objectFiles = List
            .of(new BackupObjectFile("drizzlepal-content", "content/c1/a.png", "image/png", new byte[] { 1, 2, 3, 4 }),
                new BackupObjectFile("drizzlepal-content", "content/c2/b.svg", "image/svg+xml", new byte[] { 5, 6, 7 }));

        byte[] zipBytes = BackupArchiveWriter.write(manifest, sqlFiles, objectFiles);
        BackupArchive archive = BackupArchiveReader.read(zipBytes);
        TestIo.input("entries", "manifest.json + 1 sql + 2 objects");
        TestIo.output("scriptCount", archive.scripts().size());
        TestIo.output("objectCount", archive.objects().size());
        assertEquals(2, archive.manifest().version());
        assertEquals(1, archive.scripts().size());
        assertEquals(2, archive.objects().size());
        assertEquals("content/c1/a.png", archive.objects().get(0).objectKey());
        assertEquals("image/png", archive.objects().get(0).contentType());
        assertArrayEquals(new byte[] { 1, 2, 3, 4 }, archive.objects().get(0).content());
        assertArrayEquals(new byte[] { 5, 6, 7 }, archive.objects().get(1).content());
        assertEquals("content/c2/b.svg", archive.objects().get(1).objectKey());
        assertEquals(1, archive.manifest().tables().size());
    }

    @Test
    void shouldWriteArchiveWithoutObjects() {
        BackupManifest manifest = new BackupManifest(BackupManifest.CURRENT_VERSION, "2026-01-02T03:04:05",
            List.of(new BackupManifest.TableEntry("auth", "users", 0L)), 1, 0L, null, 0, 0L);
        byte[] zipBytes = BackupArchiveWriter.write(manifest,
            List.of(new TableSqlFile("auth", "users", 0, "-- no rows")), null);
        BackupArchive archive = BackupArchiveReader.read(zipBytes);
        TestIo.input("objectFiles", "none");
        TestIo.output("objectCount", archive.objects().size());
        assertTrue(archive.objects().isEmpty());
        assertTrue(archive.manifest().objects().isEmpty());
    }

    @Test
    void shouldRejectIllegalObjectKeyOnWrite() {
        BackupManifest manifest = new BackupManifest(BackupManifest.CURRENT_VERSION, "x", List.of(), 0, 0, List
            .of(new BackupManifest.ObjectEntry("b", "a/../evil.png", null, 1L)), 1, 1L);
        TestIo.input("objectKey", "a/../evil.png");
        TestIo.output("exception", BackupExportFailedException.class.getSimpleName());
        assertThrows( BackupExportFailedException.class, () -> BackupArchiveWriter.write(manifest, List.of(), List
            .of(new BackupObjectFile("b", "a/../evil.png", null, new byte[] { 1 }))));
    }

    @Test
    void shouldRejectBucketMismatchedObjectEntryNameSlip() {
        // 对象键包含 .. 但被写入校验拒绝，读取端由 Zip Slip 校验兜底
        TestIo.input("entryName", "objects/b/../evil.png");
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> BackupArchiveReader
            .validateEntryName("objects/b/../evil.png"));
        // 反例：合法对象条目名可通过
        BackupArchiveReader.validateEntryName("objects/drizzlepal-content/content/c1/a.png");
        TestIo.output("validObjectEntry", true);
    }

}
