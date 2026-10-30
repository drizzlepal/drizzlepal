package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.valueobject.BackupObjectEntryDomainValueObj;

/**
 * 备份对象存储端口：备份包内业务对象（如内容附件）的枚举、读取与回放写入。
 * 实现位于基础设施层（MinIO），领域层只依赖本抽象；排除备份桶自身由实现保证。
 */
public interface BackupObjectStoragePortDomainPort extends DomainPort {

    /**
     * 枚举需纳入备份的业务对象清单（排除备份存储桶自身）。
     *
     * @return 对象条目列表（桶 + 对象键 + 内容类型 + 字节数）
     */
    List<BackupObjectEntryDomainValueObj> listObjects();

    /**
     * 读取一个业务对象全部内容。
     *
     * @param bucket
     *        桶名
     * @param objectKey
     *        对象键
     * @return 对象字节内容
     */
    byte[] getObject(String bucket, String objectKey);

    /**
     * 回放写入一个业务对象（存在则覆盖）。备份桶自身禁止写入，实现层负责拒绝。
     *
     * @param bucket
     *        桶名
     * @param objectKey
     *        对象键
     * @param content
     *        对象字节内容
     * @param contentType
     *        内容类型（空值取 application/octet-stream）
     */
    void putObject(String bucket, String objectKey, byte[] content, String contentType);

}
