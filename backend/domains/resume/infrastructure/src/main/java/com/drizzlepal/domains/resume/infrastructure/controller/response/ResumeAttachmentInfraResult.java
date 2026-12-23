package com.drizzlepal.domains.resume.infrastructure.controller.response;

import java.time.LocalDateTime;

/** 简历附件出参。 */
public class ResumeAttachmentInfraResult {

    /** 附件 ID。 */
    private final String id;

    /** 简历 ID。 */
    private final String resumeId;

    /** 文件名。 */
    private final String fileName;

    /** MIME 类型。 */
    private final String mimeType;

    /** 文件大小（字节）。 */
    private final long sizeBytes;

    /** 附件类型。 */
    private final String kind;

    /** 创建时间。 */
    private final LocalDateTime createdAt;

    /** 预签名/代理访问 URL。 */
    private final String url;

    /** 构造简历附件出参。 */
    public ResumeAttachmentInfraResult(String id, String resumeId, String fileName, String mimeType,
            long sizeBytes, String kind, LocalDateTime createdAt) {
        this.id = id;
        this.resumeId = resumeId;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.kind = kind;
        this.createdAt = createdAt;
        this.url = null;
    }

    /** 构造带 URL 的简历附件出参。 */
    public ResumeAttachmentInfraResult(String id, String resumeId, String fileName, String mimeType,
            long sizeBytes, String kind, String url) {
        this.id = id;
        this.resumeId = resumeId;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = 0;
        this.kind = kind;
        this.createdAt = null;
        this.url = url;
    }

    /** 获取附件 ID。 */
    public String getId() {
        return id;
    }

    /** 获取简历 ID。 */
    public String getResumeId() {
        return resumeId;
    }

    /** 获取文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 获取 MIME 类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 获取文件大小（字节）。 */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /** 获取附件类型。 */
    public String getKind() {
        return kind;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取访问 URL。 */
    public String getUrl() {
        return url;
    }

}