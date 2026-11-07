package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 清单内的对象存储条目（桶 + 对象键 + 内容类型 + 字节数）。
 */
@Data
@NoArgsConstructor
public class ObjectEntryAppModel implements ApplicationModel {

    /** 对象存储桶名。 */
    String bucket;

    /** 对象键。 */
    String objectKey;

    /** 内容类型。 */
    String contentType;

    /** 对象大小，单位字节。 */
    long size;

    /**
     * 构造对象存储条目。
     *
     * @param bucket     对象存储桶名
     * @param objectKey  对象键
     * @param contentType 内容类型
     * @param size       对象大小，单位字节
     */
    public ObjectEntryAppModel(String bucket, String objectKey, String contentType, long size) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("备份清单对象桶名不能为空");
        }
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("备份清单对象键不能为空");
        }
        if (size < 0) {
            throw new IllegalArgumentException("备份清单对象大小不能为负数");
        }
        this.bucket = bucket;
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.size = size;
    }

}
