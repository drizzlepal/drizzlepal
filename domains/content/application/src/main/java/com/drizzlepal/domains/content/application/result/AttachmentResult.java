package com.drizzlepal.domains.content.application.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

/** 内容附件结果（含对象存储预签名访问链接）。 */
public class AttachmentResult extends AbstractApplicationResult {

    private final String id;
    private final String contentId;
    private final String fileName;
    private final String mimeType;
    private final long sizeBytes;
    private final String kind;
    private final String url;

    public AttachmentResult(String id, String contentId, String fileName, String mimeType, long sizeBytes, String kind,
            String url) {
        this.id = id;
        this.contentId = contentId;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.kind = kind;
        this.url = url;
    }

    public String getId() {
        return id;
    }

    public String getContentId() {
        return contentId;
    }

    public String getFileName() {
        return fileName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getKind() {
        return kind;
    }

    public String getUrl() {
        return url;
    }

}
