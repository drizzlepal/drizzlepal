package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

/**
 * 系统备份聚合根：记录一次全库导出的备份文件元信息（对象存储键、文件名、大小、 备份表数量、总行数、包含的对象存储对象数量与字节量），审计字段由基类承载，
 * 操作人由基础设施仓储落库时注入。
 */
public class SystemBackupDomainAggregate extends AbstractAuditableAggregate {

    /** 备份 ID。 */
    private final String id;

    /** 对象存储键。 */
    private final String objectKey;

    /** 备份文件名。 */
    private final String fileName;

    /** 文件大小（字节）。 */
    private final long fileSize;

    /** 备份表数量。 */
    private final int tableCount;

    /** 备份行总数。 */
    private final long rowCount;

    /** 备份包含的对象存储对象数量。 */
    private final int objectCount;

    /** 备份包含的对象存储字节总数。 */
    private final long objectBytes;

    /**
     * 构造系统备份聚合根。
     *
     * @param id
     *        备份ID
     * @param objectKey
     *        对象存储键
     * @param fileName
     *        备份文件名
     * @param fileSize
     *        文件大小（字节）
     * @param tableCount
     *        备份表数量
     * @param rowCount
     *        备份行总数
     * @param objectCount
     *        备份包含的对象存储对象数量
     * @param objectBytes
     *        备份包含的对象存储字节总数
     */
    public SystemBackupDomainAggregate(String id, String objectKey, String fileName, long fileSize, int tableCount,
            long rowCount, int objectCount, long objectBytes) {
        requireText(id, "备份ID不能为空");
        requireText(objectKey, "对象存储键不能为空");
        requireText(fileName, "备份文件名不能为空");
        if (fileSize < 0) {
            throw new IllegalArgumentException("文件大小不能为负数");
        }
        if (tableCount < 0) {
            throw new IllegalArgumentException("备份表数量不能为负数");
        }
        if (rowCount < 0) {
            throw new IllegalArgumentException("备份行总数不能为负数");
        }
        if (objectCount < 0) {
            throw new IllegalArgumentException("备份对象数量不能为负数");
        }
        if (objectBytes < 0) {
            throw new IllegalArgumentException("备份对象字节总量不能为负数");
        }
        this.id = id;
        this.objectKey = objectKey;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.tableCount = tableCount;
        this.rowCount = rowCount;
        this.objectCount = objectCount;
        this.objectBytes = objectBytes;
    }

    /** 获取备份 ID。 */
    public String getId() {
        return id;
    }

    /** 获取对象存储键。 */
    public String getObjectKey() {
        return objectKey;
    }

    /** 获取备份文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 获取文件大小。 */
    public long getFileSize() {
        return fileSize;
    }

    /** 获取备份表数量。 */
    public int getTableCount() {
        return tableCount;
    }

    /** 获取备份行总数。 */
    public long getRowCount() {
        return rowCount;
    }

    /** 获取备份对象存储对象数量。 */
    public int getObjectCount() {
        return objectCount;
    }

    /** 获取备份对象存储字节总数。 */
    public long getObjectBytes() {
        return objectBytes;
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

}
