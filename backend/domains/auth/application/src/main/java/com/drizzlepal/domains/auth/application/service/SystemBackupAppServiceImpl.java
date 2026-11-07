package com.drizzlepal.domains.auth.application.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.drizzlepal.domains.auth.application.dto.SystemBackupDownloadAppDto;
import com.drizzlepal.domains.auth.application.dto.SystemBackupImportAppDto;
import com.drizzlepal.domains.auth.application.dto.SystemBackupAppDto;
import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidAppException;
import com.drizzlepal.domains.auth.application.exception.BackupExportFailedAppException;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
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
import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentityDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableMetadataDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.BackupDatabasePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.BackupObjectStoragePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.BackupStoragePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.SystemBackupRepositoryDomainRepository;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 系统备份服务实现：导出、历史列表、预签名下载、导入（纯 upsert 逆放）与删除的用例编排。 */
public class SystemBackupAppServiceImpl implements SystemBackupAppService, ApplicationService {

    /**
     * 备份对象键前缀
     */
    private static final String OBJECT_KEY_PREFIX = "system-backups/";

    /**
     * 最近备份列表最大条数
     */
    private static final int MAX_LIST_LIMIT = 100;

    /**
     * 备份文件名时间格式化器
     */
    private static final DateTimeFormatter FILE_NAME_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    /**
     * ZIP内容类型
     */
    private static final String ZIP_CONTENT_TYPE = "application/zip";

    /**
     * 系统备份仓储
     */
    private final SystemBackupRepositoryDomainRepository systemBackupRepository;

    /**
     * 备份数据库端口
     */
    private final BackupDatabasePortDomainPort backupDatabasePort;

    /**
     * 备份存储端口
     */
    private final BackupStoragePortDomainPort backupStoragePort;

    /**
     * 备份对象存储端口
     */
    private final BackupObjectStoragePortDomainPort backupObjectStoragePort;

    /**
     * 备份归档读取端口
     */
    private final BackupArchiveReaderAppPort backupArchiveReader;

    /**
     * 备份归档写入端口
     */
    private final BackupArchiveWriterAppPort backupArchiveWriter;

    /** 审计日志端口。 */
    private final DomainLogger domainLogger;

    /**
     * 构造系统备份应用服务。
     *
     * @param systemBackupRepository 备份仓储
     * @param backupDatabasePort     备份数据库端口
     * @param backupStoragePort      备份存储端口
     * @param backupObjectStoragePort 备份对象存储端口
     * @param domainLogger           领域日志端口
     * @param backupArchiveReader    备份归档读取端口
     * @param backupArchiveWriter    备份归档写入端口
     */
    public SystemBackupAppServiceImpl(SystemBackupRepositoryDomainRepository systemBackupRepository,
            BackupDatabasePortDomainPort backupDatabasePort, BackupStoragePortDomainPort backupStoragePort,
            BackupObjectStoragePortDomainPort backupObjectStoragePort, DomainLogger domainLogger,
            BackupArchiveReaderAppPort backupArchiveReader, BackupArchiveWriterAppPort backupArchiveWriter) {
        this.systemBackupRepository = systemBackupRepository;
        this.backupDatabasePort = backupDatabasePort;
        this.backupStoragePort = backupStoragePort;
        this.backupObjectStoragePort = backupObjectStoragePort;
        this.domainLogger = domainLogger;
        this.backupArchiveReader = backupArchiveReader;
        this.backupArchiveWriter = backupArchiveWriter;
    }

    @Override
    public SystemBackupAppDto exportBackup(String operatorId) {
        long start = System.currentTimeMillis();
        List<TableIdentityDomainValueObj> tables = backupDatabasePort.listTables();
        List<TableEntryAppModel> manifestTables = new ArrayList<>(tables.size());
        List<TableSqlFileAppModel> sqlFiles = new ArrayList<>(tables.size());
        long totalRows = 0;
        for (TableIdentityDomainValueObj table : tables) {
            TableMetadataDomainValueObj metadata = backupDatabasePort.describeTable(table);
            List<Object[]> rows = new ArrayList<>();
            long readRows = backupDatabasePort.readTableRows(table, metadata, rows::add);
            String content = String.join("\n", metadata.generateInserts(rows));
            sqlFiles.add(new TableSqlFileAppModel(table.getSchema(), table.getTable(), readRows, content));
            manifestTables.add(new TableEntryAppModel(table.getSchema(), table.getTable(), readRows));
            totalRows += readRows;
        }
        List<BackupObjectEntryDomainValueObj> objectEntries = backupObjectStoragePort.listObjects();
        List<ObjectEntryAppModel> manifestObjects = new ArrayList<>(objectEntries.size());
        List<BackupObjectFileAppModel> objectFiles = new ArrayList<>(objectEntries.size());
        long objectBytes = 0;
        for (BackupObjectEntryDomainValueObj entry : objectEntries) {
            byte[] content = backupObjectStoragePort.getObject(entry.getBucket(), entry.getObjectKey());
            if (content.length != entry.getSize()) {
                throw new BackupExportFailedAppException("备份对象实际大小与枚举不一致 objectKey=" + entry.getObjectKey());
            }
            manifestObjects.add(new ObjectEntryAppModel(entry.getBucket(), entry.getObjectKey(),
                    entry.getContentType(), entry.getSize()));
            objectFiles
                    .add(new BackupObjectFileAppModel(entry.getBucket(), entry.getObjectKey(), entry.getContentType(), content));
            objectBytes += entry.getSize();
        }
        BackupManifestAppModel manifest = new BackupManifestAppModel(BackupManifestAppModel.CURRENT_VERSION,
                LocalDateTime.now().toString(), manifestTables, manifestTables.size(), totalRows, manifestObjects,
                manifestObjects.size(), objectBytes);
        byte[] zipBytes = backupArchiveWriter.write(manifest, sqlFiles, objectFiles);
        String id = UUID.randomUUID().toString();
        String objectKey = OBJECT_KEY_PREFIX + id + ".zip";
        backupStoragePort.putObject(objectKey, new ByteArrayInputStream(zipBytes), zipBytes.length, ZIP_CONTENT_TYPE);
        String fileName = "backup-" + FILE_NAME_TIME_FORMATTER.format(LocalDateTime.now()) + ".zip";
        SystemBackupDomainAggregate saved = systemBackupRepository.save(new SystemBackupDomainAggregate(id, objectKey,
                fileName, zipBytes.length, sqlFiles.size(), totalRows, manifestObjects.size(), objectBytes));
        domainLogger.trace(System.currentTimeMillis() - start, "导出系统备份",
                Map.of("operatorId", operatorId, "id", id, "tableCount", sqlFiles.size(), "rowCount", totalRows,
                        "objectCount", manifestObjects.size(), "objectBytes", objectBytes));
        return toResult(saved);
    }

    @Override
    public List<SystemBackupAppDto> listBackups(String operatorId) {
        return systemBackupRepository.findRecent(MAX_LIST_LIMIT).stream().map(this::toResult).toList();
    }

    @Override
    public SystemBackupDownloadAppDto resolveDownload(String id, String operatorId) {
        SystemBackupDomainAggregate backup = requireActive(id);
        String url = backupStoragePort.presignedGetUrl(backup.getObjectKey());
        domainLogger.info("解析系统备份下载 operatorId={} id={}", operatorId, id);
        return new SystemBackupDownloadAppDto(url, backup.getFileName());
    }

    @Override
    public SystemBackupImportAppDto importFromStored(String id, String operatorId) {
        long start = System.currentTimeMillis();
        SystemBackupDomainAggregate backup = requireActive(id);
        domainLogger.trace(System.currentTimeMillis() - start, "导入系统备份（存量备份）",
                Map.of("operatorId", operatorId, "id", id));
        return doImport(backupStoragePort.getObject(backup.getObjectKey()), operatorId);
    }

    @Override
    public SystemBackupImportAppDto importFromUpload(InputStream zipStream, String originalName, String operatorId) {
        long start = System.currentTimeMillis();
        if (zipStream == null) {
            throw new BackupArchiveInvalidAppException("上传的备份文件为空");
        }
        byte[] zipBytes;
        try {
            zipBytes = zipStream.readAllBytes();
        } catch (IOException e) {
            throw new BackupArchiveInvalidAppException("读取上传的备份文件失败: " + e.getMessage());
        }
        domainLogger.trace(System.currentTimeMillis() - start, "导入系统备份（上传文件）",
                Map.of("operatorId", operatorId, "originalName", originalName));
        return doImport(zipBytes, operatorId);
    }

    @Override
    public void deleteBackup(String id, String operatorId) {
        long start = System.currentTimeMillis();
        SystemBackupDomainAggregate backup = requireActive(id);
        backupStoragePort.deleteObject(backup.getObjectKey());
        systemBackupRepository.deleteById(id, operatorId);
        domainLogger.trace(System.currentTimeMillis() - start, "删除系统备份", Map.of("operatorId", operatorId, "id", id));
    }

    private SystemBackupImportAppDto doImport(byte[] zipBytes, String operatorId) {
        long startedAt = System.currentTimeMillis();
        BackupArchiveAppModel archive = backupArchiveReader.read(zipBytes);
        backupDatabasePort.executeScript(archive.getScripts());
        long objectCount = 0;
        for (BackupObjectFileAppModel objectFile : archive.getObjects()) {
            backupObjectStoragePort.putObject(objectFile.getBucket(), objectFile.getObjectKey(), objectFile.getContent(),
                    objectFile.getContentType());
            objectCount++;
        }
        long statementCount = archive.getScripts().stream().mapToLong(file -> file.getStatements().size()).sum();
        long durationMs = System.currentTimeMillis() - startedAt;
        domainLogger.trace(durationMs, "导入系统备份完成",
                Map.of("operatorId", operatorId, "tableCount", archive.getScripts().size(), "statementCount",
                        statementCount, "objectCount", objectCount, "durationMs", durationMs));
        return new SystemBackupImportAppDto(archive.getScripts().size(), statementCount, (int) objectCount, durationMs);
    }

    private SystemBackupDomainAggregate requireActive(String id) {
        return systemBackupRepository.findById(id).orElseThrow(() -> new EntityNotFoundAppException("系统备份不存在: " + id));
    }

    private SystemBackupAppDto toResult(SystemBackupDomainAggregate backup) {
        return new SystemBackupAppDto(backup.getId(), backup.getFileName(), backup.getFileSize(),
                backup.getTableCount(), backup.getRowCount(), backup.getObjectCount(), backup.getObjectBytes(),
                backup.getCreatedAt());
    }

}
