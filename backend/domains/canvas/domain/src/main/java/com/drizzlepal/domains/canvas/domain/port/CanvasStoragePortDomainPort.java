package com.drizzlepal.domains.canvas.domain.port;

import java.io.InputStream;

import com.drizzlepal.domains.common.domain.port.DomainPort;

/** 画布对象存储端口。 */
public interface CanvasStoragePortDomainPort extends DomainPort {

    /**
     * 上传对象。
     *
     * @param objectKey   对象键
     * @param inputStream 输入流
     * @param size        大小（字节）
     * @param contentType MIME 类型
     */
    void putObject(String objectKey, InputStream inputStream, long size, String contentType);

    /**
     * 读取对象。
     *
     * @param objectKey 对象键
     * @return 对象输入流
     */
    InputStream getObject(String objectKey);

    /**
     * 构建资产后端代理访问路径。
     *
     * @param assetId 资产 ID
     * @return 相对访问路径
     */
    String buildAssetProxyUrl(String assetId);

}
