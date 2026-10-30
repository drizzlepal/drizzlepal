package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

import java.io.InputStream;

/**
 * 备份对象存储端口：备份 zip 的写入、读取、预签名下载与删除。 实现位于基础设施层（MinIO），领域层只依赖本抽象。
 */
public interface BackupStoragePortDomainPort extends DomainPort {

    /**
     * 上传备份对象。
     *
     * @param objectKey
     *        对象键
     * @param inputStream
     *        内容流
     * @param size
     *        内容字节数
     * @param contentType
     *        内容类型（如 application/zip）
     */
    void putObject(String objectKey, InputStream inputStream, long size, String contentType);

    /**
     * 下载备份对象全部内容（导入时回读 zip）。
     *
     * @param objectKey
     *        对象键
     * @return 对象字节内容
     */
    byte[] getObject(String objectKey);

    /**
     * 生成预签名下载链接。
     *
     * @param objectKey
     *        对象键
     * @return 预签名 GET 链接
     */
    String presignedGetUrl(String objectKey);

    /**
     * 删除备份对象（对象不存在时按成功处理）。
     *
     * @param objectKey
     *        对象键
     */
    void deleteObject(String objectKey);

}
