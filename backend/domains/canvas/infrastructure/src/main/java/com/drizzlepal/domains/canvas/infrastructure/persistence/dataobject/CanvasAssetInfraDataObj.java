package com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 画布图片资产数据对象。 */
@TableName("canvas.canvas_asset")
public class CanvasAssetInfraDataObj extends BaseAuditDO {

    /** 对象存储键。 */
    private String objectKey;

    /** 文件名。 */
    private String fileName;

    /** MIME 类型。 */
    private String mimeType;

    /** 文件大小（字节）。 */
    private long sizeBytes;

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

    /** 获取 MIME 类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 设置 MIME 类型。 */
    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    /** 获取文件大小（字节）。 */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /** 设置文件大小（字节）。 */
    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

}
