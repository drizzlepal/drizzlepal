package com.drizzlepal.domains.resume.application.dto;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 简历附件结果。 */
public class ResumeAttachmentAppDto implements ApplicationDto {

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

    /** 关联的 PDF 附件 ID（Word 转 PDF 后的关联）。 */
    private final String pdfAttachmentId;

    /** 创建时间。 */
    private final LocalDateTime createdAt;

    /** 是否已归档。 */
    private final Boolean archived;

    /** 归档时间。 */
    private final LocalDateTime archivedAt;

    /**
     * 构造简历附件结果。
     *
     * @param id               附件 ID
     * @param resumeId         简历 ID
     * @param fileName         文件名
     * @param mimeType         MIME 类型
     * @param sizeBytes        文件大小（字节）
     * @param kind             附件类型
     * @param pdfAttachmentId  关联的 PDF 附件 ID（Word 转 PDF 后的关联）
     * @param createdAt        创建时间
     * @param archived         是否已归档
     * @param archivedAt       归档时间
     */
    public ResumeAttachmentAppDto(String id, String resumeId, String fileName, String mimeType, long sizeBytes,
            String kind, String pdfAttachmentId, LocalDateTime createdAt, Boolean archived, LocalDateTime archivedAt) {
        this.id = id;
        this.resumeId = resumeId;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.kind = kind;
        this.pdfAttachmentId = pdfAttachmentId;
        this.createdAt = createdAt;
        this.archived = archived;
        this.archivedAt = archivedAt;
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

    /** 获取关联的 PDF 附件 ID（Word 转 PDF 后的关联）。 */
    public String getPdfAttachmentId() {
        return pdfAttachmentId;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 是否已归档。 */
    public Boolean getArchived() {
        return archived;
    }

    /** 获取归档时间。 */
    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

}