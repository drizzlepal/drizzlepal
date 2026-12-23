package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.port.ObjectStoragePortDomainPort;

/** 内容域对象存储端口（继承通用对象存储端口，新增内容域特有方法）。 */
public interface ContentObjectStoragePortDomainPort extends ObjectStoragePortDomainPort {

    /**
     * 构建内容附件后端代理访问 URL（相对路径，前端浏览器基于当前页面域名自动补全协议/host/端口）。
     *
     * @param contentId
     *        内容 ID
     * @param attachmentId
     *        附件 ID
     * @return 附件代理访问路径（如 /api/contents/{id}/attachments/{attachmentId}/raw）
     */
    @Override
    String buildAttachmentProxyUrl(String contentId, String attachmentId);

}
