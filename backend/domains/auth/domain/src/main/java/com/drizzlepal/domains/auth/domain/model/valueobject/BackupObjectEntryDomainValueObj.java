package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 备份范围内的对象存储对象条目（桶 + 对象键 + 内容类型 + 字节数）。
 *
 */
public class BackupObjectEntryDomainValueObj implements DomainValueObject {

    /** 备份对象所属存储桶名。 */
    private final String bucket;

    /** 备份对象键（对象在桶中的路径/名称）。 */
    private final String objectKey;

    /** 对象内容类型（MIME 类型）。 */
    private final String contentType;

    /** 对象字节大小。 */
    private final long size;

    /**
     * 构造备份对象条目。
     *
     * @param bucket      备份对象所属存储桶名
     * @param objectKey   备份对象键（对象在桶中的路径/名称）
     * @param contentType 对象内容类型（MIME 类型）
     * @param size        对象字节大小
     */
    public BackupObjectEntryDomainValueObj(String bucket, String objectKey, String contentType,
            long size) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("备份对象桶名不能为空");
        }
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("备份对象键不能为空");
        }
        if (size < 0) {
            throw new IllegalArgumentException("备份对象大小不能为负数");
        }
        this.bucket = bucket;
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.size = size;
    }

    /** 获取备份对象所属存储桶名。 */
    public String getBucket() {
        return bucket;
    }

    /** 获取备份对象键。 */
    public String getObjectKey() {
        return objectKey;
    }

    /** 获取对象内容类型。 */
    public String getContentType() {
        return contentType;
    }

    /** 获取对象字节大小。 */
    public long getSize() {
        return size;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        BackupObjectEntryDomainValueObj that = (BackupObjectEntryDomainValueObj) o;
        return size == that.size && bucket.equals(that.bucket) && objectKey.equals(that.objectKey)
                && contentType.equals(that.contentType);
    }

    @Override
    public int hashCode() {
        int result = bucket.hashCode();
        result = 31 * result + objectKey.hashCode();
        result = 31 * result + contentType.hashCode();
        result = 31 * result + Long.hashCode(size);
        return result;
    }

    @Override
    public String toString() {
        return "BackupObjectEntryDomainValueObj{bucket='" + bucket + "', objectKey='" + objectKey
                + "', contentType='" + contentType + "', size=" + size + "}";
    }

}
