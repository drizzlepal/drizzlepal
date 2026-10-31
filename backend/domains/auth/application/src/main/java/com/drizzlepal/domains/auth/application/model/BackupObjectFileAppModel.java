package com.drizzlepal.domains.auth.application.model;

import java.util.Arrays;
import com.drizzlepal.domains.common.application.model.ApplicationModel;

/**
 * 备份包内的对象存储文件条目（桶 + 对象键 + 内容类型 + 字节内容）。
 *
 * @param bucket
 *        桶名
 * @param objectKey
 *        对象键
 * @param contentType
 *        内容类型（可能为 null）
 * @param content
 *        对象字节内容
 */
public record BackupObjectFileAppModel(String bucket, String objectKey, String contentType,
        byte[] content) implements ApplicationModel {

    /**
     * 构造对象文件条目并校验必填字段（内容做防御性拷贝，空值收口为空数组）。
     *
     * @param bucket
     *        桶名
     * @param objectKey
     *        对象键
     * @param contentType
     *        内容类型
     * @param content
     *        字节内容
     */
    public BackupObjectFileAppModel {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("备份对象桶名不能为空");
        }
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("备份对象键不能为空");
        }
        content = content == null ? new byte[0] : Arrays.copyOf(content, content.length);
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
