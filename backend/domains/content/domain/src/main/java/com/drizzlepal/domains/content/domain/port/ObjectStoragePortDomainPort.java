package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

import java.io.InputStream;

/** 对象存储端口（S3 语义抽象，首期由 MinIO 实现）。 */
public interface ObjectStoragePortDomainPort extends DomainPort {

    void putObject(String objectKey, InputStream inputStream, long size, String contentType);

    void deleteObject(String objectKey);

    /** 生成对象临时 GET 直链（浏览器可直接访问下载/预览）。 */
    String presignedGetUrl(String objectKey);

    /** 读取对象输入流（后端代理下载，避免前端直连对象存储）。 */
    InputStream getObject(String objectKey);

}
