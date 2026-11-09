package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

import java.io.InputStream;

/** 对象存储端口（S3 语义抽象，首期由 MinIO 实现）。 */
public interface ObjectStoragePortDomainPort extends DomainPort {

    /** 上传对象。 */
    void putObject(String objectKey, InputStream inputStream, long size, String contentType);

    /** 删除对象。 */
    void deleteObject(String objectKey);

    /** 生成对象临时 GET 直链（浏览器可直接访问下载/预览）。 */
    String presignedGetUrl(String objectKey);

    /** 读取对象输入流（后端代理下载，避免前端直连对象存储）。 */
    InputStream getObject(String objectKey);

    /**
     * 构建附件后端代理访问 URL（相对路径，前端浏览器基于当前页面域名自动补全协议/host/端口）。
     *
     * @param contentId
     *        内容 ID
     * @param attachmentId
     *        附件 ID
     * @return 附件代理访问路径（如 /api/contents/{id}/attachments/{attachmentId}/raw）
     */
    String buildAttachmentProxyUrl(String contentId, String attachmentId);

}
