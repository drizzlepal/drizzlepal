package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 系统备份记录数据对象。 */
@TableName("system_backup")
public class SystemBackupInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 对象存储键。 */
    private String objectKey;

    /** 文件名。 */
    private String fileName;

    /** 文件大小（字节）。 */
    private long fileSize;

    /** 表数量。 */
    private int tableCount;

    /** 行数。 */
    private long rowCount;

    /** 对象数量。 */
    private int objectCount;

    /** 对象总字节数。 */
    private long objectBytes;

    /** 获取对象存储键。 */
    public String getObjectKey() {
        return objectKey;
    }

    /** 设置对象存储键。 */
    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    /** 获取文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 设置文件名。 */
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    /** 获取文件大小（字节）。 */
    public long getFileSize() {
        return fileSize;
    }

    /** 设置文件大小（字节）。 */
    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    /** 获取表数量。 */
    public int getTableCount() {
        return tableCount;
    }

    /** 设置表数量。 */
    public void setTableCount(int tableCount) {
        this.tableCount = tableCount;
    }

    /** 获取行数。 */
    public long getRowCount() {
        return rowCount;
    }

    /** 设置行数。 */
    public void setRowCount(long rowCount) {
        this.rowCount = rowCount;
    }

    /** 获取对象数量。 */
    public int getObjectCount() {
        return objectCount;
    }

    /** 设置对象数量。 */
    public void setObjectCount(int objectCount) {
        this.objectCount = objectCount;
    }

    /** 获取对象总字节数。 */
    public long getObjectBytes() {
        return objectBytes;
    }

    /** 设置对象总字节数。 */
    public void setObjectBytes(long objectBytes) {
        this.objectBytes = objectBytes;
    }

}
