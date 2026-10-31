package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 备份范围内的对象存储对象条目（桶 + 对象键 + 内容类型 + 字节数）。
 *
 * @param bucket
 *        对象所在桶名
 * @param objectKey
 *        对象键
 * @param contentType
 *        对象内容类型（可能为 null 或空）
 * @param size
 *        对象字节数
 */
public record BackupObjectEntryDomainValueObj(String bucket, String objectKey, String contentType,
        long size) implements DomainValueObject {

    /**
     * 构造对象条目并校验必填字段。
     *
     * @param bucket
     *        桶名
     * @param objectKey
     *        对象键
     * @param contentType
     *        内容类型
     * @param size
     *        字节数
     */
    public BackupObjectEntryDomainValueObj {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("备份对象桶名不能为空");
        }
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("备份对象键不能为空");
        }
        if (size < 0) {
            throw new IllegalArgumentException("备份对象大小不能为负数");
        }
    }

}
