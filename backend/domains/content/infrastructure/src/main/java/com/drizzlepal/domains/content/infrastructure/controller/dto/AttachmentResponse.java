package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

/** 内容附件响应。 */
public class AttachmentResponse implements InfrastructureResponse {

    private final String id;
    private final String contentId;
    private final String fileName;
    private final String mimeType;
    private final long sizeBytes;
    private final String kind;
    private final String url;

    /**
     * 构造 AttachmentResponse。
     *
     * @param id
     *        附件 ID
     * @param contentId
     *        内容 ID
     * @param fileName
     *        文件名
     * @param mimeType
     *        MIME 类型
     * @param sizeBytes
     *        文件大小（字节）
     * @param kind
     *        附件类别
     * @param url
     *        访问地址
     */
    public AttachmentResponse(String id, String contentId, String fileName, String mimeType, long sizeBytes,
            String kind, String url) {
        this.id = id;
        this.contentId = contentId;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.kind = kind;
        this.url = url;
    }

    /**
     * 获取附件 ID。
     *
     * @return 附件 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 获取所属内容 ID。
     *
     * @return 内容 ID
     */
    public String getContentId() {
        return contentId;
    }

    /**
     * 获取文件名。
     *
     * @return 文件名
     */
    public String getFileName() {
        return fileName;
    }

    /**
     * 获取 MIME 类型。
     *
     * @return MIME 类型
     */
    public String getMimeType() {
        return mimeType;
    }

    /**
     * 获取文件大小。
     *
     * @return 文件大小（字节）
     */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /**
     * 获取附件类别。
     *
     * @return 附件类别
     */
    public String getKind() {
        return kind;
    }

    /**
     * 获取访问地址。
     *
     * @return 访问地址
     */
    public String getUrl() {
        return url;
    }

}
