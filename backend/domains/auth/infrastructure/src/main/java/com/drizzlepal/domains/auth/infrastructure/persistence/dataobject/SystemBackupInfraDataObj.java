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

    public String getObjectKey() {
        return objectKey;
    }

    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public int getTableCount() {
        return tableCount;
    }

    public void setTableCount(int tableCount) {
        this.tableCount = tableCount;
    }

    public long getRowCount() {
        return rowCount;
    }

    public void setRowCount(long rowCount) {
        this.rowCount = rowCount;
    }

    public int getObjectCount() {
        return objectCount;
    }

    public void setObjectCount(int objectCount) {
        this.objectCount = objectCount;
    }

    public long getObjectBytes() {
        return objectBytes;
    }

    public void setObjectBytes(long objectBytes) {
        this.objectBytes = objectBytes;
    }

}
