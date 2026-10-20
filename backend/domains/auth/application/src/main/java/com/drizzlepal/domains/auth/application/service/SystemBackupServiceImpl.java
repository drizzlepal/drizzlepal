package com.drizzlepal.domains.auth.application.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.drizzlepal.domains.auth.application.backup.BackupArchive;
import com.drizzlepal.domains.auth.application.backup.BackupArchiveReader;
import com.drizzlepal.domains.auth.application.backup.BackupArchiveWriter;
import com.drizzlepal.domains.auth.application.backup.BackupManifest;
import com.drizzlepal.domains.auth.application.backup.BackupObjectFile;
import com.drizzlepal.domains.auth.application.backup.TableSqlFile;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidException;
import com.drizzlepal.domains.auth.application.exception.BackupExportFailedException;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundException;
import com.drizzlepal.domains.auth.application.service.result.SystemBackupDownloadResult;
import com.drizzlepal.domains.auth.application.service.result.SystemBackupImportResult;
import com.drizzlepal.domains.auth.application.service.result.SystemBackupResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.SystemBackup;
import com.drizzlepal.domains.auth.domain.model.valueobject.BackupObjectEntry;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentity;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableMetadata;
import com.drizzlepal.domains.auth.domain.port.BackupDatabasePort;
import com.drizzlepal.domains.auth.domain.port.BackupObjectStoragePort;
import com.drizzlepal.domains.auth.domain.port.BackupStoragePort;
import com.drizzlepal.domains.auth.domain.repository.SystemBackupRepository;
import com.drizzlepal.domains.auth.domain.service.SqlScriptGenerator;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

/** 系统备份服务实现：导出、历史列表、预签名下载、导入（纯 upsert 逆放）与删除的用例编排。 */
public class SystemBackupServiceImpl extends AbstractApplicationService implements SystemBackupService {

    private static final String OBJECT_KEY_PREFIX = "system-backups/";

    private static final int MAX_LIST_LIMIT = 100;

    private static final DateTimeFormatter FILE_NAME_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final String ZIP_CONTENT_TYPE = "application/zip";

    private final SystemBackupRepository systemBackupRepository;

    private final BackupDatabasePort backupDatabasePort;

    private final BackupStoragePort backupStoragePort;

    private final BackupObjectStoragePort backupObjectStoragePort;

    private final DomainLogger domainLogger;

    /**
     * 构造系统备份服务。
     *
     * @param systemBackupRepository
     *        系统备份仓储
     * @param backupDatabasePort
     *        备份数据库端口
     * @param backupStoragePort
     *        备份对象存储端口
     * @param backupObjectStoragePort
     *        备份业务对象存储端口
     * @param domainLogger
     *        领域日志
     */
    public SystemBackupServiceImpl(SystemBackupRepository systemBackupRepository,
            BackupDatabasePort backupDatabasePort, BackupStoragePort backupStoragePort,
            BackupObjectStoragePort backupObjectStoragePort, DomainLogger domainLogger) {
        this.systemBackupRepository = systemBackupRepository;
        this.backupDatabasePort = backupDatabasePort;
        this.backupStoragePort = backupStoragePort;
        this.backupObjectStoragePort = backupObjectStoragePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public SystemBackupResult exportBackup(String operatorId) {
        List<TableIdentity> tables = backupDatabasePort.listTables();
        List<BackupManifest.TableEntry> manifestTables = new ArrayList<>(tables.size());
        List<TableSqlFile> sqlFiles = new ArrayList<>(tables.size());
        long totalRows = 0;
        for (TableIdentity table : tables) {
            TableMetadata metadata = backupDatabasePort.describeTable(table);
            List<Object[]> rows = new ArrayList<>();
            long readRows = backupDatabasePort.readTableRows(table, metadata, rows::add);
            String content = String.join("\n", SqlScriptGenerator.generateInserts(metadata, rows));
            sqlFiles.add(new TableSqlFile(table.schema(), table.table(), readRows, content));
            manifestTables.add(new BackupManifest.TableEntry(table.schema(), table.table(), readRows));
            totalRows += readRows;
        }
        List<BackupObjectEntry> objectEntries = backupObjectStoragePort.listObjects();
        List<BackupManifest.ObjectEntry> manifestObjects = new ArrayList<>(objectEntries.size());
        List<BackupObjectFile> objectFiles = new ArrayList<>(objectEntries.size());
        long objectBytes = 0;
        for (BackupObjectEntry entry : objectEntries) {
            byte[] content = backupObjectStoragePort.getObject(entry.bucket(), entry.objectKey());
            if (content.length != entry.size()) {
                throw new BackupExportFailedException("备份对象实际大小与枚举不一致 objectKey=" + entry.objectKey());
            }
            manifestObjects.add(new BackupManifest.ObjectEntry(entry.bucket(), entry.objectKey(), entry.contentType(),
                    entry.size()));
            objectFiles.add(new BackupObjectFile(entry.bucket(), entry.objectKey(), entry.contentType(), content));
            objectBytes += entry.size();
        }
        BackupManifest manifest = new BackupManifest(BackupManifest.CURRENT_VERSION, LocalDateTime.now().toString(),
                manifestTables, manifestTables.size(), totalRows, manifestObjects, manifestObjects.size(), objectBytes);
        byte[] zipBytes = BackupArchiveWriter.write(manifest, sqlFiles, objectFiles);
        String id = UUID.randomUUID().toString();
        String objectKey = OBJECT_KEY_PREFIX + id + ".zip";
        backupStoragePort.putObject(objectKey, new ByteArrayInputStream(zipBytes), zipBytes.length, ZIP_CONTENT_TYPE);
        String fileName = "backup-" + FILE_NAME_TIME_FORMATTER.format(LocalDateTime.now()) + ".zip";
        SystemBackup saved = systemBackupRepository
                .save(new SystemBackup(id, objectKey, fileName, zipBytes.length, sqlFiles.size(), totalRows,
                        manifestObjects.size(), objectBytes));
        domainLogger.operation("导出系统备份 operatorId={} id={} tableCount={} rowCount={} objectCount={} objectBytes={}",
                operatorId, id, sqlFiles.size(), totalRows, manifestObjects.size(), objectBytes);
        return toResult(saved);
    }

    @Override
    public List<SystemBackupResult> listBackups(String operatorId) {
        return systemBackupRepository.findRecent(MAX_LIST_LIMIT).stream().map(this::toResult).toList();
    }

    @Override
    public SystemBackupDownloadResult resolveDownload(String id, String operatorId) {
        SystemBackup backup = requireActive(id);
        String url = backupStoragePort.presignedGetUrl(backup.getObjectKey());
        domainLogger.info("解析系统备份下载 operatorId={} id={}", operatorId, id);
        return new SystemBackupDownloadResult(url, backup.getFileName());
    }

    @Override
    public SystemBackupImportResult importFromStored(String id, String operatorId) {
        SystemBackup backup = requireActive(id);
        domainLogger.operation("导入系统备份（存量备份）operatorId={} id={}", operatorId, id);
        return doImport(backupStoragePort.getObject(backup.getObjectKey()), operatorId);
    }

    @Override
    public SystemBackupImportResult importFromUpload(InputStream zipStream, String originalName,
            String operatorId) {
        if (zipStream == null) {
            throw new BackupArchiveInvalidException("上传的备份文件为空");
        }
        byte[] zipBytes;
        try {
            zipBytes = zipStream.readAllBytes();
        } catch (IOException e) {
            throw new BackupArchiveInvalidException("读取上传的备份文件失败: " + e.getMessage());
        }
        domainLogger.operation("导入系统备份（上传文件）operatorId={} originalName={}", operatorId, originalName);
        return doImport(zipBytes, operatorId);
    }

    @Override
    public void deleteBackup(String id, String operatorId) {
        SystemBackup backup = requireActive(id);
        backupStoragePort.deleteObject(backup.getObjectKey());
        systemBackupRepository.deleteById(id, operatorId);
        domainLogger.operation("删除系统备份 operatorId={} id={}", operatorId, id);
    }

    private SystemBackupImportResult doImport(byte[] zipBytes, String operatorId) {
        long startedAt = System.currentTimeMillis();
        BackupArchive archive = BackupArchiveReader.read(zipBytes);
        backupDatabasePort.executeScript(archive.scripts());
        long objectCount = 0;
        for (BackupObjectFile objectFile : archive.objects()) {
            backupObjectStoragePort.putObject(objectFile.bucket(), objectFile.objectKey(), objectFile.content(),
                    objectFile.contentType());
            objectCount++;
        }
        long statementCount = archive.scripts().stream().mapToLong(file -> file.statements().size()).sum();
        long durationMs = System.currentTimeMillis() - startedAt;
        domainLogger.operation("导入系统备份完成 operatorId={} tableCount={} statementCount={} objectCount={} durationMs={}",
                operatorId, archive.scripts().size(), statementCount, objectCount, durationMs);
        return new SystemBackupImportResult(archive.scripts().size(), statementCount, (int) objectCount, durationMs);
    }

    private SystemBackup requireActive(String id) {
        return systemBackupRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("系统备份不存在: " + id));
    }

    private SystemBackupResult toResult(SystemBackup backup) {
        return new SystemBackupResult(backup.getId(), backup.getFileName(), backup.getFileSize(),
                backup.getTableCount(), backup.getRowCount(), backup.getObjectCount(), backup.getObjectBytes(),
                backup.getCreatedAt());
    }

}
