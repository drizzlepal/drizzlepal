package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

import lombok.Data;

/**
 * 备份包内的对象存储文件条目（桶 + 对象键 + 内容类型 + 字节内容）。
 */
@Data
public class BackupObjectFileAppModel implements ApplicationModel {

    /** 对象存储桶名。 */
    String bucket;

    /** 对象键。 */
    String objectKey;

    /** 内容类型。 */
    String contentType;

    /** 对象内容字节。 */
    byte[] content;

    /**
     * 构造对象存储文件条目。
     *
     * @param bucket     对象存储桶名
     * @param objectKey  对象键
     * @param contentType 内容类型
     * @param content     对象内容字节
     */
    public BackupObjectFileAppModel(String bucket, String objectKey, String contentType,
            byte[] content) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("备份对象桶名不能为空");
        }
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("备份对象键不能为空");
        }
        this.bucket = bucket;
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.content = content == null ? new byte[0] : content.clone();
    }

    /**
     * 对象内容字节数。
     *
     * @return 内容字节数
     */
    public int size() {
        return content.length;
    }

    /**
     * 是否内容为空。
     *
     * @return true 表示内容为空
     */
    public boolean isEmpty() {
        return content.length == 0;
    }

}
