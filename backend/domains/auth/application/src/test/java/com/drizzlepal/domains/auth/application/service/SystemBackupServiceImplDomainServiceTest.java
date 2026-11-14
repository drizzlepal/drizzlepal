package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.domain.service.DomainService;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatcher;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.dto.SystemBackupImportAppDto;
import com.drizzlepal.domains.auth.application.dto.SystemBackupAppDto;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidAppException;
import com.drizzlepal.domains.auth.application.exception.BackupExportFailedAppException;
import com.drizzlepal.domains.auth.application.model.BackupArchiveAppModel;
import com.drizzlepal.domains.auth.application.model.BackupManifestAppModel;
import com.drizzlepal.domains.auth.application.model.ObjectEntryAppModel;
import com.drizzlepal.domains.auth.application.model.TableEntryAppModel;
import com.drizzlepal.domains.auth.application.model.BackupObjectFileAppModel;
import com.drizzlepal.domains.auth.application.model.TableSqlFileAppModel;
import com.drizzlepal.domains.auth.application.port.BackupArchiveReaderAppPort;
import com.drizzlepal.domains.auth.application.port.BackupArchiveWriterAppPort;
import com.drizzlepal.domains.auth.domain.model.aggregate.SystemBackupDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.BackupObjectEntryDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ScriptFileDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentityDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableMetadataDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.BackupDatabasePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.BackupObjectStoragePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.BackupStoragePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.RowConsumerDomainPort;
import com.drizzlepal.domains.auth.domain.repository.SystemBackupRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SystemBackupAppServiceImpl} 单元测试：全部端口 Mockito 替身，验证导出/列表/下载/
 * 导入/删除用例编排，重点断言对象数（objectCount/对象字节数 objectBytes）的统计与回放。
 */
class SystemBackupServiceImplDomainServiceTest implements DomainService {

    private static final String OPERATOR = "integration-tester";
    private static final String BACKUP_ID = "bk-1";
    private static final String OBJECT_KEY = "system-backups/" + BACKUP_ID + ".zip";

    private final SystemBackupRepositoryDomainRepository repository = mock(
            SystemBackupRepositoryDomainRepository.class);
    private final BackupDatabasePortDomainPort database = mock(BackupDatabasePortDomainPort.class);
    private final BackupStoragePortDomainPort storage = mock(BackupStoragePortDomainPort.class);
    private final BackupObjectStoragePortDomainPort objects = mock(BackupObjectStoragePortDomainPort.class);
    private final BackupArchiveReaderAppPort backupArchiveReader = mock(BackupArchiveReaderAppPort.class);
    private final BackupArchiveWriterAppPort backupArchiveWriter = mock(BackupArchiveWriterAppPort.class);
    private final DomainLogger logger = mock(DomainLogger.class);

    private final SystemBackupAppServiceImpl service = new SystemBackupAppServiceImpl(repository, database, storage,
            objects, logger, backupArchiveReader, backupArchiveWriter);

    @BeforeEach
    void stubArchiveReader() {
        when(backupArchiveReader.read(any()))
                .thenReturn(new BackupArchiveAppModel(new BackupManifestAppModel(BackupManifestAppModel.CURRENT_VERSION,
                        "2026-01-01T00:00:00", List.of(), 0, 0L, List.of(), 0, 0L), List.of(), List.of()));
    }

    private TableIdentityDomainValueObj parent() {
        return new TableIdentityDomainValueObj("auth", "parent_item");
    }

    private TableMetadataDomainValueObj parentMetadata() {
        return new TableMetadataDomainValueObj(parent(), List.of("id", "name"), List.of("id"), List.of());
    }

    @Test
    void shouldExportBackupWithObjectStats() {
        when(database.listTables()).thenReturn(List.of(parent()));
        when(database.describeTable(parent())).thenReturn(parentMetadata());
        AtomicLong rows = new AtomicLong();
        when(database.readTableRows(any(), any(), any(RowConsumerDomainPort.class))).thenAnswer(invocation -> {
            invocation.getArgument(2, RowConsumerDomainPort.class).accept(new Object[]{ "p1", "alpha" });
            return rows.incrementAndGet();
        });

        BackupObjectEntryDomainValueObj entry = new BackupObjectEntryDomainValueObj("drizzlepal-content",
                "content/c1/a.png", "image/png", 4L);
        when(objects.listObjects()).thenReturn(List.of(entry));
        when(objects.getObject("drizzlepal-content", "content/c1/a.png")).thenReturn(new byte[]{ 1, 2, 3, 4 });
        when(backupArchiveWriter.write(any(), any(), any())).thenReturn(new byte[]{ 1, 2, 3, 4, 5, 6, 7, 8 });

        SystemBackupDomainAggregate saved = new SystemBackupDomainAggregate(BACKUP_ID, OBJECT_KEY,
                "backup-20261020-000000.zip", 1234L, 1, 1L, 1, 4L);
        when(repository.save(any())).thenReturn(saved);

        SystemBackupAppDto result = service.exportBackup(OPERATOR);

        TestIo.input("operatorId", OPERATOR);
        TestIo.output("tableCount", result.getTableCount());
        TestIo.output("rowCount", result.getRowCount());
        TestIo.output("objectCount", result.getObjectCount());
        TestIo.output("objectBytes", result.getObjectBytes());
        assertEquals(BACKUP_ID, result.getId());
        assertEquals(1, result.getTableCount());
        assertEquals(1L, result.getRowCount());
        assertEquals(1, result.getObjectCount(), "导出应统计纳入备份的对象存储对象数");
        assertEquals(4L, result.getObjectBytes(), "导出应统计对象内容总字节数");
        assertTrue(result.getFileName().matches("backup-\\d{8}-\\d{6}\\.zip"));

        verify(storage).putObject(anyString(), any(), anyLong(), eq("application/zip"));
        // 仓储落库的聚合根需携带对象统计字段
        verify(repository).save(argThat(
                (SystemBackupDomainAggregate backup) -> backup.getObjectCount() == 1 && backup.getObjectBytes() == 4L));
    }

    @Test
    void shouldRejectExportWhenObjectSizeMismatch() {
        when(database.listTables()).thenReturn(List.of());
        BackupObjectEntryDomainValueObj entry = new BackupObjectEntryDomainValueObj("drizzlepal-content",
                "content/c1/a.png", null, 100L);
        when(objects.listObjects()).thenReturn(List.of(entry));
        when(objects.getObject("drizzlepal-content", "content/c1/a.png")).thenReturn(new byte[]{ 1 });

        TestIo.input("entrySize", 100L);
        TestIo.output("actualSize", 1L);
        TestIo.output("exception", BackupExportFailedAppException.class.getSimpleName());
        assertThrows(BackupExportFailedAppException.class, () -> service.exportBackup(OPERATOR));
    }

    @Test
    void shouldListBackups() {
        SystemBackupDomainAggregate backup = new SystemBackupDomainAggregate(BACKUP_ID, OBJECT_KEY, "backup.zip", 100L,
                1, 1L, 2, 2048L);
        when(repository.findRecent(100)).thenReturn(List.of(backup));

        List<SystemBackupAppDto> results = service.listBackups(OPERATOR);

        TestIo.output("recentSize", results.size());
        assertEquals(1, results.size());
        assertEquals(2, results.get(0).getObjectCount());
        assertEquals(2048L, results.get(0).getObjectBytes());
    }

    @Test
    void shouldResolveDownloadUrl() {
        SystemBackupDomainAggregate backup = new SystemBackupDomainAggregate(BACKUP_ID, OBJECT_KEY, "backup.zip", 100L,
                1, 1L, 0, 0L);
        when(repository.findById(BACKUP_ID)).thenReturn(Optional.of(backup));
        when(storage.presignedGetUrl(OBJECT_KEY)).thenReturn("https://minio.test/" + OBJECT_KEY);

        var download = service.resolveDownload(BACKUP_ID, OPERATOR);

        TestIo.output("downloadUrl", download.getUrl());
        assertEquals("https://minio.test/" + OBJECT_KEY, download.getUrl());
        assertEquals("backup.zip", download.getFileName());
    }

    @Test
    void shouldImportStoredBackupAndReplayObjects() throws Exception {
        BackupManifestAppModel manifest = new BackupManifestAppModel(BackupManifestAppModel.CURRENT_VERSION,
                "2026-01-01T00:00:00", List.of(new TableEntryAppModel("auth", "parent_item", 1L)), 1, 1L,
                List.of(new ObjectEntryAppModel("drizzlepal-content", "content/c1/a.png", "image/png", 4L)), 1, 4L);
        List<TableSqlFileAppModel> sqlFiles = List.of(new TableSqlFileAppModel("auth", "parent_item", 1L,
                "INSERT INTO \"auth\".\"parent_item\" VALUES ('p1','alpha');"));
        List<BackupObjectFileAppModel> objectFiles = List.of(new BackupObjectFileAppModel("drizzlepal-content",
                "content/c1/a.png", "image/png", new byte[]{ 1, 2, 3, 4 }));
        when(backupArchiveWriter.write(manifest, sqlFiles, objectFiles)).thenReturn(new byte[]{ 1, 2, 3, 4 });
        byte[] zipBytes = backupArchiveWriter.write(manifest, sqlFiles, objectFiles);
        when(backupArchiveReader.read(zipBytes))
                .thenReturn(
                        new BackupArchiveAppModel(manifest,
                                List.of(new ScriptFileDomainValueObj("p1",
                                        List.of("INSERT INTO \"auth\".\"parent_item\" VALUES ('p1','alpha');"))),
                                objectFiles));

        SystemBackupDomainAggregate backup = new SystemBackupDomainAggregate(BACKUP_ID, OBJECT_KEY, "backup.zip",
                zipBytes.length, 1, 1L, 1, 4L);
        when(repository.findById(BACKUP_ID)).thenReturn(Optional.of(backup));
        when(storage.getObject(OBJECT_KEY)).thenReturn(zipBytes);

        SystemBackupImportAppDto result = service.importFromStored(BACKUP_ID, OPERATOR);

        TestIo.output("tableCount", result.getTableCount());
        TestIo.output("statementCount", result.getStatementCount());
        TestIo.output("objectCount", result.getObjectCount());
        assertEquals(1, result.getTableCount());
        assertEquals(1, result.getObjectCount(), "导入应回放并写回对象存储对象");
        verify(database).executeScript(any());
        verify(objects).putObject("drizzlepal-content", "content/c1/a.png", new byte[]{ 1, 2, 3, 4 }, "image/png");
    }

    @Test
    void shouldImportUploadedBackupFile() throws Exception {
        BackupManifestAppModel manifest = new BackupManifestAppModel(BackupManifestAppModel.CURRENT_VERSION,
                "2026-01-01T00:00:00", List.of(), 0, 0L, List.of(), 0, 0L);
        when(backupArchiveWriter.write(manifest, List.of(), null)).thenReturn(new byte[]{ 1, 2, 3 });
        byte[] zipBytes = backupArchiveWriter.write(manifest, List.of(), null);

        SystemBackupImportAppDto result = service.importFromUpload(new java.io.ByteArrayInputStream(zipBytes),
                "backup.zip", OPERATOR);

        TestIo.output("uploadedTableCount", result.getTableCount());
        assertEquals(0, result.getTableCount());
        assertEquals(0, result.getObjectCount());
    }

    @Test
    void shouldRejectEmptyUpload() {
        TestIo.output("exception", BackupArchiveInvalidAppException.class.getSimpleName());
        assertThrows(BackupArchiveInvalidAppException.class,
                () -> service.importFromUpload(null, "empty.zip", OPERATOR));
    }

    @Test
    void shouldDeleteBackup() {
        SystemBackupDomainAggregate backup = new SystemBackupDomainAggregate(BACKUP_ID, OBJECT_KEY, "backup.zip", 100L,
                1, 1L, 0, 0L);
        when(repository.findById(BACKUP_ID)).thenReturn(Optional.of(backup));

        service.deleteBackup(BACKUP_ID, OPERATOR);

        verify(storage).deleteObject(OBJECT_KEY);
        verify(repository).deleteById(BACKUP_ID, OPERATOR);
    }

}
