package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

/**
 * 系统备份聚合根：记录一次数据库导出的备份文件元信息（对象存储键、文件名、大小、
 * 备份表数量与总行数），审计字段由基类承载，操作人由基础设施仓储落库时注入。
 */
public class SystemBackup extends AbstractAuditableAggregate {

    private final String id;

    private final String objectKey;

    private final String fileName;

    private final long fileSize;

    private final int tableCount;

    private final long rowCount;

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
     */
    public SystemBackup(String id, String objectKey, String fileName, long fileSize, int tableCount, long rowCount) {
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
        this.id = id;
        this.objectKey = objectKey;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.tableCount = tableCount;
        this.rowCount = rowCount;
    }

    public String getId() {
        return id;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getFileName() {
        return fileName;
    }

    public long getFileSize() {
        return fileSize;
    }

    public int getTableCount() {
        return tableCount;
    }

    public long getRowCount() {
        return rowCount;
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

}
