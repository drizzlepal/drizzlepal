package com.drizzlepal.domains.auth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.backup.BackupArchive;
import com.drizzlepal.domains.auth.application.backup.BackupArchiveReader;
import com.drizzlepal.domains.auth.application.backup.BackupManifest;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidException;
import com.drizzlepal.domains.auth.application.service.SystemBackupService;
import com.drizzlepal.domains.auth.application.service.result.SystemBackupResult;
import com.drizzlepal.domains.auth.domain.model.valueobject.BackupObjectEntry;
import com.drizzlepal.domains.auth.domain.port.BackupObjectStoragePort;
import com.drizzlepal.domains.auth.domain.port.BackupStoragePort;

/**
 * 系统数据备份集成测试：真实 PG（Testcontainers）上验证导出 zip 结构、外键拓扑顺序、
 * 导入纯 upsert 语义（不删除多余数据）与备份记录的列表/下载/删除；对象存储与备份
 * 存储端口均用内存 Map 替身。
 */
class SystemBackupIntegrationTest extends AbstractIntegrationTest {

    private static final String OPERATOR = "integration-tester";

    private static final String PARENT_TABLE = "parent_item";

    private static final String CHILD_TABLE = "child_item";

    private static final String AUDIT_TABLE = "audit_log";

    private static final String OBJECT_BUCKET = "drizzlepal-content";

    @Autowired
    private SystemBackupService systemBackupService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private BackupStoragePort backupStoragePort;

    @MockBean
    private BackupObjectStoragePort backupObjectStoragePort;

    private final Map<String, byte[]> storedObjects = new HashMap<>();

    private final Map<String, Map<String, byte[]>> objectStore = new HashMap<>();

    @BeforeEach
    void setUpDemoTables() {
        storedObjects.clear();
        objectStore.clear();
        objectStore.put(OBJECT_BUCKET, new HashMap<>());
        doAnswer(invocation -> {
            storedObjects.put(invocation.getArgument(0), readAll(invocation.getArgument(1)));
            return null;
        }).when(backupStoragePort).putObject(any(), any(), anyLong(), any());
        when(backupStoragePort.getObject(any()))
            .thenAnswer(invocation -> storedObjects.get(invocation.getArgument(0)));
        when(backupStoragePort.presignedGetUrl(any()))
            .thenAnswer(invocation -> "https://minio.test/" + invocation.getArgument(0));
        doAnswer(invocation -> {
            storedObjects.remove(invocation.getArgument(0));
            return null;
        }).when(backupStoragePort).deleteObject(any());

        when(backupObjectStoragePort.listObjects()).thenAnswer(invocation -> objectStore.entrySet().stream()
            .flatMap(bucket -> bucket.getValue().entrySet().stream()
                .map(object -> new BackupObjectEntry(bucket.getKey(), object.getKey(), null,
                    (long) object.getValue().length)))
            .toList());
        when(backupObjectStoragePort.getObject(any(), any()))
            .thenAnswer(invocation -> objectStore.get(invocation.<String>getArgument(0))
                .get((String) invocation.getArgument(1)));
        doAnswer(invocation -> objectStore.computeIfAbsent(invocation.getArgument(0), bucket -> new HashMap<>())
            .put(invocation.getArgument(1), invocation.getArgument(2))).when(backupObjectStoragePort)
            .putObject(any(), any(), any(), any());

        jdbcTemplate.execute("DROP SCHEMA IF EXISTS backup_demo CASCADE");
        jdbcTemplate.execute("CREATE SCHEMA backup_demo");
        jdbcTemplate.execute("CREATE TABLE backup_demo.parent_item (id varchar(32) PRIMARY KEY, name text)");
        jdbcTemplate.execute("CREATE TABLE backup_demo.child_item (id varchar(32) PRIMARY KEY, "
            + "parent_id varchar(32) REFERENCES backup_demo.parent_item(id), note text)");
        jdbcTemplate.execute("CREATE TABLE backup_demo.audit_log (message text)");
        jdbcTemplate.update("INSERT INTO backup_demo.parent_item VALUES ('p1', 'alpha')");
        jdbcTemplate.update("INSERT INTO backup_demo.child_item VALUES ('c1', 'p1', 'first')");
        jdbcTemplate.update("INSERT INTO backup_demo.audit_log VALUES ('r1'), ('r2')");
    }

    @Test
    void shouldExportZipWithTopologicalOrderAndImportPureUpsert() {
        objectStore.get(OBJECT_BUCKET).put("content/c1/a.png", new byte[] { 1, 2, 3, 4 });
        SystemBackupResult exported = systemBackupService.exportBackup(OPERATOR);
        TestIo.input("exportedId", exported.id());
        TestIo.output("tableCount", exported.tableCount());
        TestIo.output("rowCount", exported.rowCount());
        assertTrue(exported.tableCount() >= 3);
        assertTrue(exported.rowCount() >= 4);
        assertEquals(1, exported.objectCount(), "备份应统计对象存储对象数");
        assertEquals(4, exported.objectBytes());
        assertTrue(exported.fileName().matches("backup-\\d{8}-\\d{6}\\.zip"));

        byte[] zipBytes = storedObjects.get("system-backups/" + exported.id() + ".zip");
        assertNotNull(zipBytes, "导出的 zip 应上传到对象存储");
        BackupArchive archive = BackupArchiveReader.read(zipBytes);
        TestIo.output("manifestTables", archive.manifest().tables().size());
        TestIo.output("archiveObjects", archive.objects().stream()
            .map(o -> o.bucket() + ":" + o.objectKey()).toList());
        assertEquals(BackupManifest.CURRENT_VERSION, archive.manifest().version());
        assertEquals(1, archive.objects().size());
        assertArrayEquals(new byte[] { 1, 2, 3, 4 }, archive.objects().get(0).content());
        List<String> scriptNames = archive.scripts().stream().map(s -> s.name()).toList();
        TestIo.output("backupDemoScripts", scriptNames.stream().filter(n -> n.contains("backup_demo")).toList());
        int parentIndex = scriptNames.indexOf("sql/backup_demo/parent_item.sql");
        int childIndex = scriptNames.indexOf("sql/backup_demo/child_item.sql");
        assertTrue(parentIndex >= 0 && childIndex >= 0);
        assertTrue(parentIndex < childIndex, "父表脚本必须排在子表之前");

        jdbcTemplate.update("UPDATE backup_demo.parent_item SET name = 'changed' WHERE id = 'p1'");
        jdbcTemplate.update("INSERT INTO backup_demo.parent_item VALUES ('p2', 'omega')");
        jdbcTemplate.update("INSERT INTO backup_demo.child_item VALUES ('c2', 'p1', 'extra')");
        jdbcTemplate.update("DELETE FROM backup_demo.child_item WHERE id = 'c1'");
        jdbcTemplate.update("INSERT INTO backup_demo.audit_log VALUES ('r3')");

        var imported = systemBackupService.importFromStored(exported.id(), OPERATOR);
        TestIo.output("importedTableCount", imported.tableCount());
        TestIo.output("importedStatementCount", imported.statementCount());
        TestIo.output("importedObjectCount", imported.objectCount());
        assertTrue(imported.tableCount() >= 3);
        assertTrue(imported.statementCount() > 0);
        assertEquals(1, imported.objectCount(), "导入应回放对象存储对象");
        assertArrayEquals(new byte[] { 1, 2, 3, 4 }, objectStore.get(OBJECT_BUCKET).get("content/c1/a.png"),
            "导入回放应把对象内容写回对象存储");
        objectStore.get(OBJECT_BUCKET).remove("content/c1/a.png");

        String restoredName = jdbcTemplate.queryForObject(
            "SELECT name FROM backup_demo.parent_item WHERE id = 'p1'", String.class);
        TestIo.output("restoredName", restoredName);
        assertEquals("alpha", restoredName, "导入应把已修改数据 upsert 回备份值");
        Integer p2Count = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM backup_demo.parent_item WHERE id = 'p2'", Integer.class);
        assertEquals(1, p2Count, "备份外新增的数据不允许被删除");
        Integer c1Count = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM backup_demo.child_item WHERE id = 'c1'", Integer.class);
        assertEquals(1, c1Count, "被删除的行应由备份恢复");
        Integer c2Count = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM backup_demo.child_item WHERE id = 'c2'", Integer.class);
        assertEquals(1, c2Count, "备份外新增的子行不允许被删除");
        Integer auditCount = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM backup_demo.audit_log", Integer.class);
        TestIo.output("auditRowCount", auditCount);
        assertEquals(5, auditCount, "无主键表 upsert 为 DO NOTHING，原行保留且备份行重复插入");
    }

    @Test
    void shouldListDownloadAndDeleteBackup() {
        SystemBackupResult exported = systemBackupService.exportBackup(OPERATOR);
        TestIo.input("exportedId", exported.id());

        List<SystemBackupResult> recent = systemBackupService.listBackups(OPERATOR);
        TestIo.output("recentSize", recent.size());
        assertTrue(recent.stream().anyMatch(r -> r.id().equals(exported.id())));

        var download = systemBackupService.resolveDownload(exported.id(), OPERATOR);
        TestIo.output("downloadUrl", download.url());
        TestIo.output("downloadFileName", download.fileName());
        assertEquals("https://minio.test/system-backups/" + exported.id() + ".zip", download.url());
        assertEquals(exported.fileName(), download.fileName());

        systemBackupService.deleteBackup(exported.id(), OPERATOR);
        boolean stillListed = systemBackupService.listBackups(OPERATOR).stream()
            .anyMatch(r -> r.id().equals(exported.id()));
        TestIo.output("stillListed", stillListed);
        assertFalse(stillListed, "删除后列表不应再包含该备份");
        assertFalse(storedObjects.containsKey("system-backups/" + exported.id() + ".zip"),
            "删除备份应同时移除对象存储文件");
    }

    @Test
    void shouldRejectZipSlipArchiveOnUploadImport() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String manifestJson = "{\"version\":1,\"createdAt\":\"2026-01-02T03:04:05\",\"tables\":[],"
            + "\"totalTables\":0,\"totalRows\":0}";
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            zip.putNextEntry(new ZipEntry("manifest.json"));
            zip.write(manifestJson.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("../../evil.sql"));
            zip.write("DELETE FROM backup_demo.parent_item;".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        byte[] maliciousZip = out.toByteArray();
        TestIo.input("entryName", "../../evil.sql");
        TestIo.output("exception", BackupArchiveInvalidException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidException.class, () -> systemBackupService.importFromUpload(
            new ByteArrayInputStream(maliciousZip), "evil.zip", OPERATOR));
    }

    private static byte[] readAll(InputStream inputStream) {
        try {
            return inputStream.readAllBytes();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

}
