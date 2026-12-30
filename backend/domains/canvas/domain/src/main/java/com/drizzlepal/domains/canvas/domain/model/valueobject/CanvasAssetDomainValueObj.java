package com.drizzlepal.domains.canvas.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 画布图片资产元数据。 */
public final class CanvasAssetDomainValueObj extends AbstractDomainValueObject {

    /**
     * 资产标识
     */
    private final String id;

    /**
     * 对象存储键
     */
    private final String objectKey;

    /**
     * 文件名
     */
    private final String fileName;

    /**
     * MIME 类型
     */
    private final String mimeType;

    /**
     * 文件大小（字节）
     */
    private final long sizeBytes;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 构造画布图片资产元数据。
     *
     * @param id        资产标识
     * @param objectKey 对象存储键
     * @param fileName  文件名
     * @param mimeType  MIME 类型
     * @param sizeBytes 文件大小（字节）
     * @param createdAt 创建时间
     */
    public CanvasAssetDomainValueObj(String id, String objectKey, String fileName, String mimeType,
            long sizeBytes, LocalDateTime createdAt) {
        this.id = id;
        this.objectKey = objectKey;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.createdAt = createdAt;
    }

    /** 获取资产标识。 */
    public String getId() {
        return id;
    }

    /** 获取对象存储键。 */
    public String getObjectKey() {
        return objectKey;
    }

    /** 获取文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 获取 MIME 类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 获取文件大小（字节）。 */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
